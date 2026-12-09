package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fashionshop.inventory.application.dto.LowStockQuery;
import com.fashionshop.inventory.application.dto.LowStockView;
import com.fashionshop.inventory.application.port.driving.StockQueryUseCase;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.application.PageRequest;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import com.fashionshop.shared.web.PageQuery;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of the low-stock list; the use case is mocked. */
@WebMvcTest(LowStockController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(username = "kho1", roles = "STAFF")
class LowStockControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    StockQueryUseCase stockQuery;

    @Test
    void INV10_answersAPageWithLabelsAndTheThreeNumbers() {
        var row = new LowStockView("RN1024-WHT-42", "Nhịp Run", "Trắng", "42", 3, 1, 2);
        given(stockQuery.listLowStock(new LowStockQuery(new PageRequest(1, PageQuery.DEFAULT_SIZE))))
                .willReturn(new Page<>(List.of(row), 1, PageQuery.DEFAULT_SIZE, 1));

        var result = mvc.get().uri("/api/v1/admin/stock/low").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.items[0].skuCode").isEqualTo("RN1024-WHT-42");
        assertThat(result).bodyJson().extractingPath("$.items[0].available").isEqualTo(2);
        assertThat(result).bodyJson().extractingPath("$.page.totalItems").isEqualTo(1);
    }

    /** Out-of-range paging is clamped like every page-numbered list, never refused. */
    @Test
    void INV10_pagingOutOfRangeIsClamped() {
        given(stockQuery.listLowStock(new LowStockQuery(new PageRequest(1, PageQuery.MAX_SIZE))))
                .willReturn(new Page<>(List.of(), 1, PageQuery.MAX_SIZE, 0));

        mvc.get().uri("/api/v1/admin/stock/low?page=0&size=1000").exchange();

        verify(stockQuery).listLowStock(new LowStockQuery(new PageRequest(1, PageQuery.MAX_SIZE)));
    }
}
