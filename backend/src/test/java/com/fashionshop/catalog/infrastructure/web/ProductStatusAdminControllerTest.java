package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fashionshop.catalog.application.dto.ArchiveProductCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.PublishProductCommand;
import com.fashionshop.catalog.application.port.driving.ArchiveProductUseCase;
import com.fashionshop.catalog.application.port.driving.PublishProductUseCase;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of publishing and archiving; the rules are in ProductPublishRulesTest and ProductStatusTransitionTest. */
@WebMvcTest(ProductStatusAdminController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(roles = "ADMIN")
class ProductStatusAdminControllerTest {

    private static final UUID PRODUCT = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    PublishProductUseCase publishProduct;

    @MockitoBean
    ArchiveProductUseCase archiveProduct;

    @Test
    void CAT19_passesTheVersionOnAndAnswers200WithTheNewETag() {
        given(publishProduct.execute(any())).willReturn(withStatus("ACTIVE", 6));

        var result = mvc.post()
                .uri("/api/v1/admin/products/" + PRODUCT + "/publish")
                .header(HttpHeaders.IF_MATCH, "\"5\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.OK).hasHeader(HttpHeaders.ETAG, "\"6\"");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("ACTIVE");
        assertThat(result).bodyJson().extractingPath("$.firstPublishedAt").isEqualTo("2026-12-05T03:00:00Z");
        verify(publishProduct).execute(new PublishProductCommand(PRODUCT, 5));
    }

    @Test
    void CAT21_passesTheVersionOnAndAnswers200WithTheNewETag() {
        given(archiveProduct.execute(any())).willReturn(withStatus("ARCHIVED", 8));

        var result = mvc.post()
                .uri("/api/v1/admin/products/" + PRODUCT + "/archive")
                .header(HttpHeaders.IF_MATCH, "\"7\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.OK).hasHeader(HttpHeaders.ETAG, "\"8\"");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("ARCHIVED");
        verify(archiveProduct).execute(new ArchiveProductCommand(PRODUCT, 7));
    }

    @Test
    void CAT21_withoutIfMatchIs428() {
        var result =
                mvc.post().uri("/api/v1/admin/products/" + PRODUCT + "/archive").exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(archiveProduct);
    }

    @Test
    void CAT19_withoutIfMatchIs428() {
        var result =
                mvc.post().uri("/api/v1/admin/products/" + PRODUCT + "/publish").exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(publishProduct);
    }

    private static ProductView withStatus(String status, long version) {
        return new ProductView(
                PRODUCT,
                "nhip-run",
                "Giày chạy bộ Nhịp Run",
                "Đệm êm.",
                "Lưới",
                "Giặt tay",
                new ProductView.CategoryView("giay/chay-bo", "Chạy bộ"),
                "UNISEX",
                null,
                status,
                NOW,
                5,
                false,
                List.of(),
                version,
                NOW,
                NOW);
    }
}
