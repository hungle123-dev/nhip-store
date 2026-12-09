package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fashionshop.inventory.application.dto.RecordStockMovementCommand;
import com.fashionshop.inventory.application.dto.StockMovementView;
import com.fashionshop.inventory.application.port.driving.RecordStockMovementUseCase;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of stock movements; the use case is mocked (its rules: service and domain tests). */
@WebMvcTest(StockAdminController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(username = "kho1", roles = "STAFF")
class StockAdminControllerTest {

    private static final String MOVEMENTS = "/api/v1/admin/stock/RN1024-WHT-42/movements";
    private static final UUID INTENT = UUID.fromString("0190a3c4-7b2e-7c1d-9e8f-123456789abc");

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    RecordStockMovementUseCase recordMovement;

    @Test
    void INV01_passesTheChangeAndTheSignedInUserOnAndAnswers201() {
        given(recordMovement.execute(any()))
                .willReturn(new StockMovementView(
                        UUID.randomUUID(), "RN1024-WHT-42", 5, "RECEIPT", null, "kho1", Instant.EPOCH, 15, 2, 13));

        var result = mvc.post()
                .uri(MOVEMENTS)
                .header("Idempotency-Key", INTENT.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 5, "reason": "RECEIPT"}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.available").isEqualTo(13);
        verify(recordMovement)
                .execute(new RecordStockMovementCommand("RN1024-WHT-42", 5, "RECEIPT", null, "kho1", INTENT));
    }

    @Test
    void INV03_anUnknownReasonOrALongNoteIs400() {
        var badReason = mvc.post()
                .uri(MOVEMENTS)
                .header("Idempotency-Key", INTENT.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 5, "reason": "LOST"}
                        """)
                .exchange();
        var longNote = mvc.post()
                .uri(MOVEMENTS)
                .header("Idempotency-Key", INTENT.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 5, "reason": "OTHER", "note": "%s"}
                        """.formatted("a".repeat(501)))
                .exchange();

        assertThat(badReason).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(longNote).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(longNote).bodyJson().extractingPath("$.errors[0].field").isEqualTo("note");
        verifyNoInteractions(recordMovement);
    }

    @Test
    void INV02_aChangeOutsideTheFormatLimitIs400() {
        var result = mvc.post()
                .uri(MOVEMENTS)
                .header("Idempotency-Key", INTENT.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 100001, "reason": "STOCKTAKE"}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(recordMovement);
    }

    @Test
    void INV07_withoutAKeyIs400IdempotencyKeyRequired() {
        var result = mvc.post()
                .uri(MOVEMENTS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 5, "reason": "RECEIPT"}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("IDEMPOTENCY_KEY_REQUIRED");
        verifyNoInteractions(recordMovement);
    }

    @Test
    void INV07_aKeyThatIsNotAUuidIs400ValidationFailed() {
        var result = mvc.post()
                .uri(MOVEMENTS)
                .header("Idempotency-Key", "bam-luu-lan-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"change": 5, "reason": "RECEIPT"}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("Idempotency-Key");
        verifyNoInteractions(recordMovement);
    }

    /** The API enum mirrors the domain one; the service maps by name, so a missing value would be a 500. */
    @Test
    void apiReasonsMatchTheDomainReasons() {
        assertThat(Arrays.stream(ApiMovementReason.values()).map(Enum::name))
                .containsExactlyElementsOf(Arrays.stream(com.fashionshop.inventory.domain.model.MovementReason.values())
                        .map(Enum::name)
                        .toList());
    }

    /** A note the web lets through but the domain refuses would be a 500, not a 400. */
    @Test
    void noteLimitMatchesTheDomain() {
        assertThat(StockMovementRequest.MAX_NOTE)
                .isEqualTo(com.fashionshop.inventory.domain.valueobject.StockChange.MAX_NOTE_LENGTH);
    }
}
