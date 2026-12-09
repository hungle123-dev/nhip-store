package com.fashionshop.inventory.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import com.fashionshop.catalog.CatalogApi;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.port.driven.StockReadPort;
import com.fashionshop.inventory.application.port.driven.StockRepositoryPort;
import com.fashionshop.inventory.application.port.driving.AvailabilityQueryUseCase;
import com.fashionshop.inventory.application.port.driving.RecordStockMovementUseCase;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.inventory.domain.valueobject.CustomerLowStockThreshold;
import com.fashionshop.inventory.domain.valueobject.LowStockThreshold;
import com.fashionshop.shared.application.IdempotencyPort;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.security.Roles;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.lang.reflect.Modifier;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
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
 * BR-54 for inventory as a table, on the real services behind method security (see CatalogAccessMatrixTest
 * for why a web slice test cannot check this). US-23: STAFF works the stock as much as ADMIN, and reads it
 * (INV-09, INV-10). Size availability is for everyone, guests included (INV-11).
 */
@SpringJUnitConfig(InventoryAccessMatrixTest.Services.class)
class InventoryAccessMatrixTest {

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

    /** Columns in {@link Caller} order. */
    private static final List<Outcome> STAFF_WORK =
            List.of(Outcome.ALLOWED, Outcome.ALLOWED, Outcome.DENIED, Outcome.DENIED);

    private static final List<Outcome> EVERYONE =
            List.of(Outcome.ALLOWED, Outcome.ALLOWED, Outcome.ALLOWED, Outcome.ALLOWED);

    private static final List<Row> MATRIX = List.of(
            new Row(
                    RecordStockMovementUseCase.class,
                    "execute",
                    STAFF_WORK,
                    ctx -> ctx.getBean(RecordStockMovementUseCase.class)
                            .execute(new RecordStockMovementCommand(
                                    "RN1024-WHT-42", 1, "RECEIPT", null, "u1", UUID.randomUUID()))),
            new Row(
                    StockQueryUseCase.class,
                    "getLevel",
                    STAFF_WORK,
                    ctx -> ctx.getBean(StockQueryUseCase.class).getLevel("RN1024-WHT-42")),
            new Row(
                    StockQueryUseCase.class,
                    "listMovements",
                    STAFF_WORK,
                    ctx -> ctx.getBean(StockQueryUseCase.class)
                            .listMovements(new LedgerQuery("RN1024-WHT-42", null, 20))),
            new Row(
                    StockQueryUseCase.class,
                    "listLowStock",
                    STAFF_WORK,
                    ctx -> ctx.getBean(StockQueryUseCase.class)
                            .listLowStock(new LowStockQuery(new PageRequest(1, 24)))),
            new Row(
                    AvailabilityQueryUseCase.class,
                    "getAvailability",
                    EVERYONE,
                    ctx -> ctx.getBean(AvailabilityQueryUseCase.class).getAvailability("RN1024-WHT")));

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

    /** A new use case without a row turns this red (lesson G8.03 11.3). */
    @Test
    void everyMethodOfEveryDrivingPortHasARow() {
        var operations = new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("com.fashionshop.inventory.application.port.driving")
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
            return Outcome.ALLOWED;
        } catch (AccessDeniedException | AuthenticationException refused) {
            return Outcome.DENIED;
        } catch (RuntimeException passedTheCheck) {
            // Unknown size, rule violation: the use case ran, so the caller was let in.
            return Outcome.ALLOWED;
        }
    }

    private static void signInAs(Caller caller) {
        var role = switch (caller) {
            case ADMIN -> Roles.ADMIN;
            case STAFF -> Roles.STAFF;
            case CUSTOMER -> Roles.CUSTOMER;
            case ANONYMOUS -> null;
        };
        if (role == null) {
            return;
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new TestingAuthenticationToken("u1", "n/a", "ROLE_" + role));
        SecurityContextHolder.setContext(context);
    }

    record Row(String operation, List<Outcome> outcomes, Consumer<ApplicationContext> call) {

        Row(Class<?> port, String method, List<Outcome> outcomes, Consumer<ApplicationContext> call) {
            this(port.getSimpleName() + "#" + method, outcomes, call);
        }
    }

    /** The real service with mocked ports: no web, no database. */
    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @Import({RecordStockMovementService.class, StockQueryService.class, AvailabilityQueryService.class})
    static class Services {

        @Bean
        CatalogApi catalog() {
            return mock(CatalogApi.class);
        }

        @Bean
        StockRepositoryPort stock() {
            return mock(StockRepositoryPort.class);
        }

        @Bean
        LowStockThreshold lowStockThreshold() {
            return new LowStockThreshold(5);
        }

        @Bean
        CustomerLowStockThreshold customerLowStockThreshold() {
            return new CustomerLowStockThreshold(3);
        }

        @Bean
        StockReadPort stockReads() {
            return mock(StockReadPort.class);
        }

        /** Claims every key as new, so the call goes through to the guarded work. */
        @Bean
        IdempotencyPort idempotency() {
            return mock(IdempotencyPort.class, CALLS_REAL_METHODS);
        }

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-06T03:00:00Z"), ZoneOffset.UTC);
        }
    }
}
