package com.fashionshop.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.shared.domain.DomainException;
import com.fashionshop.shared.domain.ErrorCategory;
import com.fashionshop.shared.domain.ErrorCode;
import com.fashionshop.shared.domain.StaleVersionException;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Every error leaves the API as RFC 9457 Problem Details with a {@code code} (lesson G4.03 8, 14.2). */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.ProbeController.class)
@Import({SecurityConfigTestAccess.class, GlobalExceptionHandlerTest.ProbeController.class})
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void businessErrorUsesItsErrorCode() {
        var result = mvc.get().uri("/api/v1/probe/sold-out").exchange();

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("OUT_OF_STOCK");
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("https://nhip.example/problems/out-of-stock");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Size 42 vừa hết.");
    }

    /** CAT-20 needs the details in the body; an argument named like a standard field must not replace it. */
    @Test
    void businessErrorCarriesItsArgumentsApartFromTheStandardFields() {
        var result = mvc.get().uri("/api/v1/probe/sold-out").exchange();

        assertThat(result).bodyJson().extractingPath("$.arguments.size").isEqualTo("42");
        assertThat(result).bodyJson().extractingPath("$.arguments.status").isEqualTo("SOLD_OUT");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(409);
    }

    @Test
    void refusalByMethodSecurityIs403NotA500() {
        var result = mvc.get().uri("/api/v1/probe/method-security").exchange();

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
        // A refusal by URL rule and one by @PreAuthorize must look the same to the client.
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("https://nhip.example/problems/forbidden");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(Problems.FORBIDDEN_DETAIL);
    }

    @Test
    void unexpectedErrorHidesInternals() throws Exception {
        var result = mvc.get().uri("/api/v1/probe/boom").exchange();

        assertThat(result).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INTERNAL_ERROR");
        assertThat(result.getResponse().getContentAsString())
                .doesNotContain("IllegalStateException", "secret connection string", "at com.");
    }

    @Test
    void invalidBodyListsFieldViolations() {
        var result = mvc.post()
                .uri("/api/v1/probe/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("name");
    }

    /** GEN-03: a bad query parameter is the same kind of error as a bad body, with the name the client used. */
    @Test
    void GEN03_invalidRequestParameterListsItLikeABodyField() {
        var result = mvc.get().uri("/api/v1/probe/search?q=toolong").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("q");
    }

    @Test
    void malformedJsonIsAProblem() {
        var result = mvc.post()
                .uri("/api/v1/probe/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not json")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void wrongMethodIs405WithAllowHeader() {
        var result = mvc.delete().uri("/api/v1/probe/items").exchange();

        assertThat(result).hasStatus(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(result).hasHeader("Allow", "POST");
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("METHOD_NOT_ALLOWED");
    }

    @Test
    void wrongContentTypeIs415() {
        var result = mvc.post()
                .uri("/api/v1/probe/items")
                .contentType(MediaType.TEXT_PLAIN)
                .content("name=x")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void unknownPathIs404Problem() {
        var result = mvc.get().uri("/api/v1/nothing-here").exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void everyCategoryHasAnHttpStatus() {
        assertThat(GlobalExceptionHandler.statusOf(ErrorCategory.NOT_FOUND)).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(GlobalExceptionHandler.statusOf(ErrorCategory.CONFLICT)).isEqualTo(HttpStatus.CONFLICT);
        assertThat(GlobalExceptionHandler.statusOf(ErrorCategory.RULE_VIOLATION))
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(GlobalExceptionHandler.statusOf(ErrorCategory.STALE_VERSION))
                .isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(GlobalExceptionHandler.statusOf(ErrorCategory.UNSUPPORTED_CONTENT))
                .isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void missingIfMatchIs428() {
        var result = mvc.put().uri("/api/v1/probe/versioned").exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("PRECONDITION_REQUIRED");
    }

    @Test
    void staleIfMatchIs412() {
        var result = mvc.put()
                .uri("/api/v1/probe/versioned")
                .header("If-Match", "\"3\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_FAILED);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("STALE_VERSION");
    }

    @Test
    void concurrentCommitIs412() {
        var result = mvc.put().uri("/api/v1/probe/lost-race").exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_FAILED);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("STALE_VERSION");
    }

    enum ProbeError implements ErrorCode {
        OUT_OF_STOCK;

        @Override
        public String code() {
            return name();
        }

        @Override
        public ErrorCategory category() {
            return ErrorCategory.CONFLICT;
        }
    }

    static final class SoldOutException extends DomainException {
        SoldOutException() {
            super(ProbeError.OUT_OF_STOCK, "Size 42 vừa hết.", Map.of("size", "42", "status", "SOLD_OUT"));
        }
    }

    record CreateItemRequest(@NotBlank String name) {}

    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/probe/sold-out")
        void soldOut() {
            throw new SoldOutException();
        }

        @GetMapping("/api/v1/probe/method-security")
        void methodSecurity() {
            throw new AccessDeniedException("Access Denied");
        }

        @GetMapping("/api/v1/probe/boom")
        void boom() {
            throw new IllegalStateException("secret connection string");
        }

        @PostMapping("/api/v1/probe/items")
        void create(@Valid @RequestBody CreateItemRequest request) {}

        @GetMapping("/api/v1/probe/search")
        void search(@RequestParam(name = "q") @Size(max = 3) String text) {}

        @PutMapping("/api/v1/probe/versioned")
        void versioned(@RequestHeader(name = "If-Match", required = false) @Nullable String ifMatch) {
            long expected = ETags.requireVersion(ifMatch);
            throw new StaleVersionException("probe", expected, 4);
        }

        @PutMapping("/api/v1/probe/lost-race")
        void lostRace() {
            throw new OptimisticLockingFailureException("row was updated by another transaction");
        }
    }
}
