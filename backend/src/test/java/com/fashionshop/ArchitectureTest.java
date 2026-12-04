package com.fashionshop;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rules from docs/engineering/coding-conventions.md 9 that Spring Modulith does not check.
 * Layer packages are module-relative: {@code com.fashionshop.<module>.internal.<layer>}.
 */
@AnalyzeClasses(packages = "com.fashionshop", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsFrameworkFree = noClasses()
            .that()
            .resideInAPackage("..internal.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "..internal.web..", "..internal.persistence..")
            .because("the domain holds business rules only (hexagonal core)");

    @ArchTest
    static final ArchRule webDoesNotTouchPersistence = noClasses()
            .that()
            .resideInAPackage("..internal.web..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..internal.persistence..")
            .because("controllers go through application services");

    @ArchTest
    static final ArchRule transactionalMethodsOnlyInApplicationLayer = methods()
            .that()
            .areAnnotatedWith(Transactional.class)
            .should()
            .beDeclaredInClassesThat()
            .resideInAPackage("..internal.application..")
            .because("transaction boundaries belong to use cases");

    @ArchTest
    static final ArchRule transactionalClassesOnlyInApplicationLayer = classes()
            .that()
            .areAnnotatedWith(Transactional.class)
            .should()
            .resideInAPackage("..internal.application..")
            .because("transaction boundaries belong to use cases");

    @ArchTest
    static final ArchRule noFieldInjection = noClasses()
            .should()
            .dependOnClassesThat()
            .haveFullyQualifiedName("org.springframework.beans.factory.annotation.Autowired")
            .because("constructor injection only");

    @ArchTest
    static final ArchRule noSystemClock = noClasses()
            .that()
            .resideOutsideOfPackage("com.fashionshop.shared.config..")
            .should()
            .callMethod(java.time.Instant.class, "now")
            .orShould()
            .callMethod(java.time.LocalDateTime.class, "now")
            .orShould()
            .callMethod(java.time.OffsetDateTime.class, "now")
            .because("time comes from the injected Clock");
}
