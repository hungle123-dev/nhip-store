package com.fashionshop.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.shared.domain.DomainException;
import com.fashionshop.shared.domain.ErrorCode;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    enum ProbeError implements ErrorCode {
        OUT_OF_STOCK(409);

        private final int httpStatus;

        ProbeError(int httpStatus) {
            this.httpStatus = httpStatus;
        }

        @Override
        public String code() {
            return name();
        }

        @Override
        public int httpStatus() {
            return httpStatus;
        }
    }

    static final class SoldOutException extends DomainException {
        SoldOutException() {
            super(ProbeError.OUT_OF_STOCK, "Size 42 vừa hết.", Map.of("size", "42"));
        }
    }

    record CreateItemRequest(@NotBlank String name) {}

    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/probe/sold-out")
        void soldOut() {
            throw new SoldOutException();
        }

        @GetMapping("/api/v1/probe/boom")
        void boom() {
            throw new IllegalStateException("secret connection string");
        }

        @PostMapping("/api/v1/probe/items")
        void create(@Valid @RequestBody CreateItemRequest request) {}
    }
}
