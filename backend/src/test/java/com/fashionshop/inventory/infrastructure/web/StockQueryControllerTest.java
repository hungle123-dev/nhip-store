package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fashionshop.inventory.application.dto.LedgerCursor;
import com.fashionshop.inventory.application.dto.LedgerLineView;
import com.fashionshop.inventory.application.dto.LedgerPageView;
import com.fashionshop.inventory.application.dto.LedgerQuery;
import com.fashionshop.inventory.application.dto.StockLevelView;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import com.fashionshop.shared.web.Cursors;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of stock reads; the use case is mocked. */
@WebMvcTest(StockQueryController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(username = "kho1", roles = "STAFF")
class StockQueryControllerTest {

    private static final String STOCK = "/api/v1/admin/stock/RN1024-WHT-42";
    private static final LedgerLineView LINE = new LedgerLineView(
            UUID.randomUUID(), -2, 8, "DAMAGED", "Rách hộp", "kho1", Instant.parse("2026-12-07T03:00:00Z"));

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    StockQueryUseCase stockQuery;

    @Test
    void INV09_answersTheThreeNumbers() {
        given(stockQuery.getLevel("RN1024-WHT-42")).willReturn(new StockLevelView("RN1024-WHT-42", 10, 3, 7));

        var result = mvc.get().uri(STOCK).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.available").isEqualTo(7);
    }

    /** The cursor handed out with one page comes back as the position the next page starts after. */
    @Test
    void INV09_theNextCursorLeadsToThePageAfterIt() throws Exception {
        var last = LINE.position();
        given(stockQuery.listMovements(new LedgerQuery("RN1024-WHT-42", null, 1)))
                .willReturn(new LedgerPageView(List.of(LINE), last));
        given(stockQuery.listMovements(new LedgerQuery("RN1024-WHT-42", last, 1)))
                .willReturn(new LedgerPageView(List.of(), null));

        var first = mvc.get().uri(STOCK + "/movements?limit=1").exchange();
        String cursor = JsonPath.read(first.getResponse().getContentAsString(), "$.nextCursor");
        var second =
                mvc.get().uri(STOCK + "/movements?limit=1&cursor=" + cursor).exchange();

        assertThat(first).bodyJson().extractingPath("$.items[0].reason").isEqualTo("DAMAGED");
        assertThat(first).bodyJson().extractingPath("$.items[0].onHandAfter").isEqualTo(8);
        assertThat(second).hasStatusOk();
        assertThat(second).bodyJson().doesNotHavePath("$.nextCursor");
        verify(stockQuery).listMovements(new LedgerQuery("RN1024-WHT-42", last, 1));
    }

    @Test
    void INV09_aCursorWeDidNotHandOutIs400() {
        var notBase64 = mvc.get().uri(STOCK + "/movements?cursor=%%%").exchange();
        var wrongParts = mvc.get()
                .uri(STOCK + "/movements?cursor=" + Cursors.encode("2026-12-07T03:00:00Z"))
                .exchange();
        var notATime = mvc.get()
                .uri(STOCK + "/movements?cursor=" + Cursors.encode("hôm qua", "x"))
                .exchange();

        for (var result : List.of(notBase64, wrongParts, notATime)) {
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
            assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("cursor");
        }
        verifyNoInteractions(stockQuery);
    }

    @Test
    void INV09_withoutALimitAsksForTheDefault() {
        given(stockQuery.listMovements(any())).willReturn(new LedgerPageView(List.of(), null));

        mvc.get().uri(STOCK + "/movements").exchange();

        verify(stockQuery).listMovements(new LedgerQuery("RN1024-WHT-42", null, LedgerQuery.DEFAULT_LIMIT));
    }

    @Test
    void INV09_theCursorIsOpaqueButRoundTrips() {
        var position = new LedgerCursor(Instant.parse("2026-12-07T03:00:00.123456Z"), UUID.randomUUID());

        assertThat(LedgerCursorParam.decode(LedgerCursorParam.encode(position))).isEqualTo(position);
    }
}
