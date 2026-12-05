package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.application.service.CatalogAccessMatrixTest.Outcome.ALLOWED;
import static com.fashionshop.catalog.application.service.CatalogAccessMatrixTest.Outcome.DENIED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.ChangeVariantPriceCommand;
import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.application.dto.RemoveSkuCommand;
import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.catalog.application.dto.UpdateVariantCommand;
import com.fashionshop.catalog.application.port.driven.CategoryRepositoryPort;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.AddSkuUseCase;
import com.fashionshop.catalog.application.port.driving.AddVariantUseCase;
import com.fashionshop.catalog.application.port.driving.ChangeVariantPriceUseCase;
import com.fashionshop.catalog.application.port.driving.CreateProductUseCase;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveSkuUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateProductDetailsUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateVariantUseCase;
import com.fashionshop.catalog.domain.CatalogFixtures;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.shared.security.Roles;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * BR-54 for the catalog as a table: who may call each use case (lesson G8.03 11, the matrix is the spec).
 *
 * <p>It runs the real services behind Spring's method security, because that proxy is the check. The web
 * slice tests mock the use cases, so {@code @PreAuthorize} never runs there: that is how slice 2a let STAFF
 * edit products while every test was green (CAT-26).
 */
@SpringJUnitConfig(CatalogAccessMatrixTest.Services.class)
class CatalogAccessMatrixTest {

    enum Outcome {
        ALLOWED,
        DENIED
    }

    enum Caller {
        ADMIN,
        STAFF,
        CUSTOMER,
        ANONYMOUS
    }

    /** One row per driving port; columns in {@link Caller} order. */
    private static final Map<Class<?>, List<Outcome>> MATRIX = Map.of(
            ProductQueryUseCase.class, List.of(ALLOWED, ALLOWED, DENIED, DENIED), // CAT-27
            CreateProductUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED), // CAT-26 from here on
            UpdateProductDetailsUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED),
            AddVariantUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED),
            UpdateVariantUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED),
            ChangeVariantPriceUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED),
            AddSkuUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED),
            RemoveSkuUseCase.class, List.of(ALLOWED, DENIED, DENIED, DENIED));

    private static final UUID PRODUCT = UUID.randomUUID();

    /** One call per port. Arguments only need to reach the use case: what it decides next does not matter. */
    private static final Map<Class<?>, Consumer<ApplicationContext>> CALLS = Map.of(
            ProductQueryUseCase.class,
            ctx -> ctx.getBean(ProductQueryUseCase.class).getProduct(PRODUCT),
            CreateProductUseCase.class,
            ctx -> ctx.getBean(CreateProductUseCase.class).execute(new CreateProductCommand(Ports.details("nhip-run"))),
            UpdateProductDetailsUseCase.class,
            ctx -> ctx.getBean(UpdateProductDetailsUseCase.class)
                    .execute(new UpdateProductDetailsCommand(PRODUCT, 0, Ports.details("nhip-run"))),
            AddVariantUseCase.class,
            ctx -> ctx.getBean(AddVariantUseCase.class)
                    .execute(new AddVariantCommand(
                            PRODUCT, 0, "RN1024-WHT", "Trắng", "WHITE", Ports.listPrice(1_890_000))),
            UpdateVariantUseCase.class,
            ctx -> ctx.getBean(UpdateVariantUseCase.class)
                    .execute(new UpdateVariantCommand(PRODUCT, 0, "RN1024-WHT", "Trắng", "WHITE")),
            ChangeVariantPriceUseCase.class,
            ctx -> ctx.getBean(ChangeVariantPriceUseCase.class)
                    .execute(new ChangeVariantPriceCommand(PRODUCT, 0, "RN1024-WHT", Ports.listPrice(1_890_000))),
            AddSkuUseCase.class,
            ctx -> ctx.getBean(AddSkuUseCase.class)
                    .execute(new AddSkuCommand(PRODUCT, 0, "RN1024-WHT", "42", 42, null)),
            RemoveSkuUseCase.class,
            ctx -> ctx.getBean(RemoveSkuUseCase.class)
                    .execute(new RemoveSkuCommand(PRODUCT, 0, "RN1024-WHT", "RN1024-WHT-42")));

    @Autowired
    ApplicationContext context;

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    static Stream<Arguments> cells() {
        return MATRIX.entrySet().stream()
                .flatMap(row -> Stream.of(Caller.values())
                        .map(caller -> Arguments.of(
                                Named.of(row.getKey().getSimpleName(), row.getKey()),
                                caller,
                                row.getValue().get(caller.ordinal()))));
    }

    @ParameterizedTest(name = "{1} calls {0}: {2}")
    @MethodSource("cells")
    void BR54_eachRoleMayCallOnlyItsUseCases(Class<?> port, Caller caller, Outcome expected) {
        signInAs(caller);

        assertThat(outcomeOf(CALLS.get(port))).isEqualTo(expected);
    }

    /** Lesson G8.03 11.3: a new use case without a row turns this red, so nobody forgets to decide who may call it. */
    @Test
    void everyDrivingPortHasARowAndACall() {
        var ports = new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("com.fashionshop.catalog.application.port.driving")
                        .stream()
                        .filter(JavaClass::isInterface)
                        .map(JavaClass::getName)
                        .collect(Collectors.toSet());

        assertThat(MATRIX.keySet()).extracting(Class::getName).containsExactlyInAnyOrderElementsOf(ports);
        assertThat(CALLS.keySet()).isEqualTo(MATRIX.keySet());
    }

    private Outcome outcomeOf(Consumer<ApplicationContext> call) {
        try {
            call.accept(context);
            return ALLOWED;
        } catch (AccessDeniedException | AuthenticationException refused) {
            return DENIED;
        } catch (RuntimeException passedTheCheck) {
            // Not found, stale version, rule violation: the use case ran, so the caller was let in.
            return ALLOWED;
        }
    }

    private static void signInAs(Caller caller) {
        if (caller == Caller.ANONYMOUS) {
            return;
        }
        var role = switch (caller) {
            case ADMIN -> Roles.ADMIN;
            case STAFF -> Roles.STAFF;
            case CUSTOMER -> Roles.CUSTOMER;
            case ANONYMOUS -> throw new IllegalStateException();
        };
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new TestingAuthenticationToken("u1", "n/a", "ROLE_" + role));
        SecurityContextHolder.setContext(context);
    }

    /** The real services and editor, with mocked driven ports: no web, no database. */
    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @Import({
        ProductEditor.class,
        ProductQueryService.class,
        CreateProductService.class,
        UpdateProductDetailsService.class,
        AddVariantService.class,
        UpdateVariantService.class,
        ChangeVariantPriceService.class,
        AddSkuService.class,
        RemoveSkuService.class
    })
    static class Services {

        @Bean
        ProductRepositoryPort products() {
            return mock(ProductRepositoryPort.class);
        }

        @Bean
        CategoryRepositoryPort categories() {
            return mock(CategoryRepositoryPort.class);
        }

        @Bean
        CatalogPolicy policy() {
            return CatalogFixtures.POLICY;
        }

        @Bean
        Clock clock() {
            return Clock.fixed(CatalogFixtures.NOW, ZoneOffset.UTC);
        }
    }
}
