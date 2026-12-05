package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fashionshop.catalog.application.dto.ProductListQuery;
import com.fashionshop.catalog.application.dto.ProductSummaryView;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.port.driving.AddSkuUseCase;
import com.fashionshop.catalog.application.port.driving.AddVariantUseCase;
import com.fashionshop.catalog.application.port.driving.ChangeVariantPriceUseCase;
import com.fashionshop.catalog.application.port.driving.CreateProductUseCase;
import com.fashionshop.catalog.application.port.driving.ProductQueryUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveSkuUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateProductDetailsUseCase;
import com.fashionshop.catalog.application.port.driving.UpdateVariantUseCase;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.catalog.domain.exception.IdentifierTakenException;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.shared.application.Page;
import com.fashionshop.shared.domain.StaleVersionException;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * The HTTP contract of product editing: status codes, headers and error codes. Use cases are mocked; their
 * rules are covered by domain unit tests and the end-to-end flow by ProductAdminApiIT (lesson G5.03 3).
 */
@WebMvcTest(ProductAdminController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(roles = "ADMIN")
class ProductAdminControllerTest {

    private static final String PRODUCTS = "/api/v1/admin/products";
    private static final Instant NOW = Instant.parse("2026-12-04T03:00:00Z");
    private static final String VALID_BODY = """
            {"slug": "nhip-run", "name": "Giày chạy bộ Nhịp Run", "description": "", "material": "Lưới",
             "care": "Giặt tay", "category": "giay/chay-bo", "gender": "UNISEX"}
            """;

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    CreateProductUseCase createProduct;

    @MockitoBean
    ProductQueryUseCase productQuery;

    @MockitoBean
    UpdateProductDetailsUseCase updateDetails;

    @MockitoBean
    AddVariantUseCase addVariant;

    @MockitoBean
    UpdateVariantUseCase updateVariant;

    @MockitoBean
    ChangeVariantPriceUseCase changePrice;

    @MockitoBean
    AddSkuUseCase addSku;

    @MockitoBean
    RemoveSkuUseCase removeSku;

    @Test
    void createAnswers201WithLocationAndETag() {
        var view = sampleView();
        given(createProduct.execute(any())).willReturn(view);

        var result = mvc.post()
                .uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).hasHeader(HttpHeaders.LOCATION, PRODUCTS + "/" + view.id());
        assertThat(result).hasHeader(HttpHeaders.ETAG, "\"0\"");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("DRAFT");
        assertThat(result).bodyJson().extractingPath("$.category.path").isEqualTo("giay/chay-bo");
    }

    /** GEN-08, BR-62: ISO-8601 in UTC with its zone, never epoch numbers or a local time without a zone. */
    @Test
    void BR62_timesAreWrittenAsIsoInstantsInUtc() {
        given(productQuery.getProduct(any())).willReturn(sampleView());

        var result = mvc.get().uri(PRODUCTS + "/" + UUID.randomUUID()).exchange();

        assertThat(result).bodyJson().extractingPath("$.createdAt").isEqualTo("2026-12-04T03:00:00Z");
        assertThat(result).bodyJson().extractingPath("$.updatedAt").isEqualTo("2026-12-04T03:00:00Z");
    }

    @Test
    void badFormatIs400AndNeverReachesTheUseCase() {
        var result = mvc.post()
                .uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY.replace("nhip-run", "Nhịp Run!"))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("slug");
        verifyNoInteractions(createProduct);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customersCannotEditProducts() {
        var result = mvc.post()
                .uri(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        verifyNoInteractions(createProduct);
    }

    @Test
    void unknownProductIs404() {
        var id = UUID.randomUUID();
        given(productQuery.getProduct(id)).willThrow(CatalogItemNotFoundException.product(new ProductId(id)));

        var result = mvc.get().uri(PRODUCTS + "/" + id).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void editWithoutIfMatchIs428() {
        var result = mvc.put()
                .uri(PRODUCTS + "/" + UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(updateDetails);
    }

    @Test
    void editOfAnOldVersionIs412() {
        given(updateDetails.execute(any())).willThrow(new StaleVersionException("product", 1, 2));

        var result = mvc.put()
                .uri(PRODUCTS + "/" + UUID.randomUUID())
                .header(HttpHeaders.IF_MATCH, "\"1\"")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_FAILED);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("STALE_VERSION");
    }

    @Test
    void takenVariantCodeIs409() {
        given(addVariant.execute(any()))
                .willThrow(new IdentifierTakenException(CatalogErrorCode.VARIANT_CODE_TAKEN, "Đã dùng.", "RN1024-WHT"));

        var result = mvc.post()
                .uri(PRODUCTS + "/" + UUID.randomUUID() + "/variants")
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code": "RN1024-WHT", "colorName": "Trắng", "colorFamily": "WHITE",
                         "price": {"listPrice": 2900000}}
                        """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VARIANT_CODE_TAKEN");
    }

    @Test
    void businessRuleViolationIs422() {
        given(changePrice.execute(any()))
                .willThrow(
                        new CatalogRuleViolationException(CatalogErrorCode.INVALID_PRICE, "Giá sale sai.", Map.of()));

        var result = mvc.put()
                .uri(PRODUCTS + "/" + UUID.randomUUID() + "/variants/RN1024-WHT/price")
                .header(HttpHeaders.IF_MATCH, "\"3\"")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"listPrice\": 2900000, \"salePrice\": 3000000}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_PRICE");
    }

    @Test
    void unknownColourwayIs404() {
        given(changePrice.execute(any())).willThrow(CatalogItemNotFoundException.variant("NOT-A-CODE"));

        var result = mvc.put()
                .uri(PRODUCTS + "/" + UUID.randomUUID() + "/variants/not-a-code/price")
                .header(HttpHeaders.IF_MATCH, "\"3\"")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"listPrice\": 2900000}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VARIANT_NOT_FOUND");
    }

    @Test
    void removeSkuAnswers204WithTheNewETag() {
        var view = sampleView();
        given(removeSku.execute(any())).willReturn(view);

        var result = mvc.delete()
                .uri(PRODUCTS + "/" + UUID.randomUUID() + "/variants/RN1024-WHT/skus/RN1024-WHT-42")
                .header(HttpHeaders.IF_MATCH, "\"2\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).hasHeader(HttpHeaders.ETAG, "\"0\"");
    }

    /** A view as the application returns it: plain values, no domain objects (lesson G3.07 8.3). */
    @Test
    void CAT24_listAnswersAPageOfRows() {
        var row = new ProductSummaryView(
                UUID.randomUUID(),
                "nhip-run",
                "Giày chạy bộ Nhịp Run",
                "DRAFT",
                new ProductView.CategoryView("giay/chay-bo", "Chạy bộ"),
                2,
                5,
                NOW,
                3);
        given(productQuery.listProducts(any())).willReturn(new Page<>(List.of(row), 1, 24, 1));

        var result = mvc.get().uri(PRODUCTS).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.items[0].slug").isEqualTo("nhip-run");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.items[0].colourwayCount")
                .isEqualTo(2);
        assertThat(result).bodyJson().extractingPath("$.items[0].version").isEqualTo(3);
        assertThat(result).bodyJson().extractingPath("$.page.totalItems").isEqualTo(1);
    }

    @Test
    void CAT28_listTakesSeveralStatusesAndClampsThePageSize() {
        given(productQuery.listProducts(any())).willReturn(new Page<>(List.of(), 1, 48, 0));

        var result = mvc.get()
                .uri(PRODUCTS + "?status=DRAFT&status=ACTIVE&q=giay&page=0&size=999")
                .exchange();

        assertThat(result).hasStatusOk();
        verify(productQuery).listProducts(new ProductListQuery(1, 48, Set.of("DRAFT", "ACTIVE"), "giay"));
    }

    @Test
    void CAT28_anUnknownStatusIs400NamingTheField() {
        var result = mvc.get().uri(PRODUCTS + "?status=SOLD_OUT").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("status");
        verifyNoInteractions(productQuery);
    }

    @Test
    void CAT29_aSearchLongerThan100CharactersIs400() {
        var result = mvc.get().uri(PRODUCTS + "?q=" + "a".repeat(101)).exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("q");
        verifyNoInteractions(productQuery);
    }

    private static ProductView sampleView() {
        return new ProductView(
                UUID.randomUUID(),
                "nhip-run",
                "Giày chạy bộ Nhịp Run",
                "",
                "Lưới",
                "Giặt tay",
                new ProductView.CategoryView("giay/chay-bo", "Chạy bộ"),
                "UNISEX",
                null,
                "DRAFT",
                null,
                5,
                false,
                List.of(),
                0,
                NOW,
                NOW);
    }
}
