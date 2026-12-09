package com.fashionshop.catalog.application.service;

import static com.fashionshop.catalog.application.service.CatalogAccessMatrixTest.Outcome.ALLOWED;
import static com.fashionshop.catalog.application.service.CatalogAccessMatrixTest.Outcome.DENIED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.application.dto.AddSkuCommand;
import com.fashionshop.catalog.application.dto.AddVariantCommand;
import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.application.dto.ChangeVariantPriceCommand;
import com.fashionshop.catalog.application.dto.CreateProductCommand;
import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.catalog.application.dto.RemoveSkuCommand;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.catalog.application.dto.UpdateProductDetailsCommand;
import com.fashionshop.catalog.application.dto.UpdateVariantCommand;
import com.fashionshop.catalog.application.port.driven.CategoryMenuPort;
import com.fashionshop.catalog.application.port.driven.CategoryRepositoryPort;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import com.fashionshop.catalog.application.port.driven.ProductListPort;
import com.fashionshop.catalog.application.port.driven.ProductRepositoryPort;
import com.fashionshop.catalog.application.port.driving.AddImageUseCase;
import com.fashionshop.catalog.application.port.driving.AddSkuUseCase;
import com.fashionshop.catalog.application.port.driving.AddVariantUseCase;
import com.fashionshop.catalog.application.port.driving.ArchiveProductUseCase;
import com.fashionshop.catalog.application.port.driving.CategoryMenuUseCase;
import com.fashionshop.catalog.application.port.driving.ChangeVariantPriceUseCase;
import com.fashionshop.catalog.application.port.driving.CreateProductUseCase;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.catalog.application.port.driving.PublishProductUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveImageUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveSkuUseCase;
import com.fashionshop.catalog.application.port.driving.ReorderImagesUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateProductDetailsUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateVariantUseCase;
import com.fashionshop.catalog.domain.CatalogFixtures;
import com.fashionshop.catalog.domain.TestImages;
import com.fashionshop.catalog.domain.valueobject.CatalogPolicy;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.security.Roles;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.lang.reflect.Modifier;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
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

    /** CAT-27: STAFF reads the catalog. Columns in {@link Caller} order. */
    private static final List<Outcome> READ = List.of(ALLOWED, ALLOWED, DENIED, DENIED);

    /** CAT-26: only ADMIN changes it. */
    private static final List<Outcome> WRITE = List.of(ALLOWED, DENIED, DENIED, DENIED);

    /** NAV-01: the shop's menu is for everyone, guests included. */
    private static final List<Outcome> EVERYONE = List.of(ALLOWED, ALLOWED, ALLOWED, ALLOWED);

    private static final UUID PRODUCT = UUID.randomUUID();

    /**
     * One row per method of every driving port, not per port: a port that gains a second method would
     * otherwise keep one tested method and one that nobody checks. Arguments only need to reach the use
     * case; what it decides next does not matter.
     */
    private static final List<Row> MATRIX = List.of(
            new Row(
                    CategoryMenuUseCase.class,
                    "getTree",
                    EVERYONE,
                    ctx -> ctx.getBean(CategoryMenuUseCase.class).getTree()),
            new Row(
                    CategoryMenuUseCase.class,
                    "getCategory",
                    EVERYONE,
                    ctx -> ctx.getBean(CategoryMenuUseCase.class).getCategory("giay")),
            new Row(
                    ProductQueryUseCase.class,
                    "getProduct",
                    READ,
                    ctx -> ctx.getBean(ProductQueryUseCase.class).getProduct(PRODUCT)),
            new Row(
                    ProductQueryUseCase.class,
                    "listProducts",
                    READ,
                    ctx -> ctx.getBean(ProductQueryUseCase.class)
                            .listProducts(new ProductListQuery(new PageRequest(1, 24), Set.of(), null))),
            new Row(
                    CreateProductUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(CreateProductUseCase.class)
                            .execute(new CreateProductCommand(Ports.details("nhip-run")))),
            new Row(
                    UpdateProductDetailsUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(UpdateProductDetailsUseCase.class)
                            .execute(new UpdateProductDetailsCommand(PRODUCT, 0, Ports.details("nhip-run")))),
            new Row(
                    AddVariantUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(AddVariantUseCase.class)
                            .execute(new AddVariantCommand(
                                    PRODUCT, 0, "RN1024-WHT", "Trắng", "WHITE", Ports.listPrice(1_890_000)))),
            new Row(
                    UpdateVariantUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(UpdateVariantUseCase.class)
                            .execute(new UpdateVariantCommand(PRODUCT, 0, "RN1024-WHT", "Trắng", "WHITE"))),
            new Row(
                    ChangeVariantPriceUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(ChangeVariantPriceUseCase.class)
                            .execute(new ChangeVariantPriceCommand(
                                    PRODUCT, 0, "RN1024-WHT", Ports.listPrice(1_890_000)))),
            new Row(
                    AddSkuUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(AddSkuUseCase.class)
                            .execute(new AddSkuCommand(PRODUCT, 0, "RN1024-WHT", "42", 42, null))),
            new Row(
                    RemoveSkuUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(RemoveSkuUseCase.class)
                            .execute(new RemoveSkuCommand(PRODUCT, 0, "RN1024-WHT", "RN1024-WHT-42"))),
            new Row(
                    AddImageUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(AddImageUseCase.class)
                            .execute(new AddImageCommand(
                                    PRODUCT, 0, "RN1024-WHT", null, new BytesImageFileInput(TestImages.png())))),
            new Row(
                    ReorderImagesUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(ReorderImagesUseCase.class)
                            .execute(new ReorderImagesCommand(PRODUCT, 0, "RN1024-WHT", List.of()))),
            new Row(
                    RemoveImageUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(RemoveImageUseCase.class)
                            .execute(new RemoveImageCommand(PRODUCT, 0, "RN1024-WHT", UUID.randomUUID()))),
            new Row(
                    PublishProductUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(PublishProductUseCase.class).execute(new PublishProductCommand(PRODUCT, 0))),
            new Row(
                    ArchiveProductUseCase.class,
                    "execute",
                    WRITE,
                    ctx -> ctx.getBean(ArchiveProductUseCase.class).execute(new ArchiveProductCommand(PRODUCT, 0))));

    @Autowired
    ApplicationContext context;

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    static Stream<Arguments> cells() {
        return MATRIX.stream()
                .flatMap(row -> Stream.of(Caller.values())
                        .map(caller -> Arguments.of(
                                Named.of(row.operation(), row),
                                caller,
                                row.outcomes().get(caller.ordinal()))));
    }

    @ParameterizedTest(name = "{1} calls {0}: {2}")
    @MethodSource("cells")
    void BR54_eachRoleMayCallOnlyItsUseCases(Row row, Caller caller, Outcome expected) {
        signInAs(caller);

        assertThat(outcomeOf(row.call())).isEqualTo(expected);
    }

    /**
     * Lesson G8.03 11.3: a new use case, or a new method on an existing one, without a row turns this red, so
     * nobody forgets to decide who may call it.
     */
    @Test
    void everyMethodOfEveryDrivingPortHasARow() {
        var operations = new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("com.fashionshop.catalog.application.port.driving")
                        .stream()
                        .filter(JavaClass::isInterface)
                        .map(JavaClass::reflect)
                        .flatMap(port -> Stream.of(port.getMethods())
                                .filter(method -> !method.isDefault() && !Modifier.isStatic(method.getModifiers()))
                                .map(method -> port.getSimpleName() + "#" + method.getName()))
                        .collect(Collectors.toSet());

        assertThat(MATRIX).extracting(Row::operation).containsExactlyInAnyOrderElementsOf(operations);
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

    record Row(String operation, List<Outcome> outcomes, Consumer<ApplicationContext> call) {

        Row(Class<?> port, String method, List<Outcome> outcomes, Consumer<ApplicationContext> call) {
            this(port.getSimpleName() + "#" + method, outcomes, call);
        }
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
        RemoveSkuService.class,
        AddImageService.class,
        ReorderImagesService.class,
        RemoveImageService.class,
        PublishProductService.class,
        ArchiveProductService.class,
        CategoryMenuService.class
    })
    static class Services {

        @Bean
        ProductRepositoryPort products() {
            return mock(ProductRepositoryPort.class);
        }

        @Bean
        ProductListPort productList() {
            return mock(ProductListPort.class);
        }

        @Bean
        ImageStoragePort images() {
            return mock(ImageStoragePort.class);
        }

        @Bean
        CategoryRepositoryPort categories() {
            return mock(CategoryRepositoryPort.class);
        }

        @Bean
        CategoryMenuPort menu() {
            return mock(CategoryMenuPort.class);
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
