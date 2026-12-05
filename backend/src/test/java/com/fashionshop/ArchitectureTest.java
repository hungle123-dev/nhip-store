package com.fashionshop;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rules from docs/engineering/coding-conventions.md 9 that Spring Modulith does not check. Every business
 * module has three rings, {@code com.fashionshop.<module>.{domain,application,infrastructure}}, and
 * dependencies point inwards only (docs/engineering/repo-structure.md 3).
 */
@AnalyzeClasses(packages = "com.fashionshop", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    /** Lesson G3.07 6: the domain uses the JDK and nothing else, so its rules outlive any framework. */
    @ArchTest
    static final ArchRule domainIsPlainJava = classes()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "org.jspecify..", "..domain..")
            .because("the domain holds business rules only; storage and HTTP are adapters (lesson G3.07 6, 8.4)");

    @ArchTest
    static final ArchRule applicationDoesNotKnowAdapters = noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "..infrastructure..",
                    "com.fashionshop.shared.web..",
                    "com.fashionshop.shared.persistence..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "org.springframework.data..",
                    "org.springframework.web..")
            .because("use cases reach storage and callers only through ports in application.port");

    @ArchTest
    static final ArchRule webTalksOnlyToDrivingPorts = noClasses()
            .that()
            .resideInAPackage("..infrastructure.web..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "..domain..",
                    "..application.service..",
                    "..application.port.driven..",
                    "..infrastructure.persistence..")
            .because("controllers call use case interfaces with commands and get views back; the API must not"
                    + " change when the domain does (lesson G3.07 8.3)");

    @ArchTest
    static final ArchRule controllersLiveInWeb = classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .and()
            .resideOutsideOfPackage("com.fashionshop.shared..")
            .should()
            .resideInAPackage("..infrastructure.web..")
            .because("HTTP is a driving adapter");

    @ArchTest
    static final ArchRule jpaEntitiesLiveInPersistence = classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should()
            .resideInAPackage("..infrastructure.persistence..")
            .andShould()
            .haveSimpleNameEndingWith("JpaEntity")
            .because("table mapping is an adapter concern; the domain is not shaped by tables (lesson G3.07 8.4)");

    @ArchTest
    static final ArchRule onlyPersistenceRestoresAggregates = noClasses()
            .that()
            .resideOutsideOfPackages("..infrastructure.persistence..", "..domain..")
            .should()
            .callMethodWhere(describe(
                    "a domain restore() factory",
                    call -> call.getName().equals("restore")
                            && call.getTargetOwner().getPackageName().contains(".domain.")))
            .because("restore() skips the creation rules; new objects go through factories like Product.draft");

    @ArchTest
    static final ArchRule transactionalMethodsOnlyInApplicationLayer = methods()
            .that()
            .areAnnotatedWith(Transactional.class)
            .should()
            .beDeclaredInClassesThat()
            .resideInAPackage("..application.service..")
            .because("transaction boundaries belong to use cases");

    @ArchTest
    static final ArchRule transactionalClassesOnlyInApplicationLayer = classes()
            .that()
            .areAnnotatedWith(Transactional.class)
            .should()
            .resideInAPackage("..application.service..")
            .because("transaction boundaries belong to use cases");

    /**
     * Deny by default (lesson G8.03 3): a use case with no {@code @PreAuthorize} would be open to anyone who
     * gets past the coarse URL rule, and no test would notice.
     */
    @ArchTest
    static final ArchRule everyUseCaseDeclaresWhoMayCallIt = classes()
            .that()
            .resideInAPackage("..application.service..")
            .and()
            .implement(describe(
                    "a driving port", javaClass -> javaClass.getPackageName().contains(".application.port.driving")))
            .should()
            .beAnnotatedWith(PreAuthorize.class)
            .because("each use case names the permission it needs (BR-54, shared.security.Permissions)");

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
