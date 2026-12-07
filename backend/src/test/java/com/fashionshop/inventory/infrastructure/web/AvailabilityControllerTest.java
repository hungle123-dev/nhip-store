package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fashionshop.inventory.application.dto.AvailabilityView;
import com.fashionshop.inventory.application.dto.SizeAvailabilityView;
import com.fashionshop.inventory.application.port.driving.AvailabilityQueryUseCase;
import com.fashionshop.inventory.domain.exception.InventoryException;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of size availability, asked with no credentials; the use case is mocked. */
@WebMvcTest(AvailabilityController.class)
@Import(SecurityConfigTestAccess.class)
class AvailabilityControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AvailabilityQueryUseCase availability;

    @Test
    void INV11_answersAStatusPerSizeToAGuest() {
        given(availability.getAvailability("RN1024-WHT"))
                .willReturn(new AvailabilityView(
                        "RN1024-WHT", List.of(new SizeAvailabilityView("RN1024-WHT-42", "42", "LOW_STOCK"))));

        var result = mvc.get().uri("/api/v1/variants/RN1024-WHT/availability").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.sizes[0].skuCode").isEqualTo("RN1024-WHT-42");
        assertThat(result).bodyJson().extractingPath("$.sizes[0].status").isEqualTo("LOW_STOCK");
        assertThat(result.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
    }

    @Test
    void INV11_aColourwayNotOnSaleIs404() {
        given(availability.getAvailability("NOPE-WHT")).willThrow(InventoryException.variantNotFound("NOPE-WHT"));

        var result = mvc.get().uri("/api/v1/variants/NOPE-WHT/availability").exchange();

        assertThat(result).hasStatus(404);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VARIANT_NOT_FOUND");
    }
}
