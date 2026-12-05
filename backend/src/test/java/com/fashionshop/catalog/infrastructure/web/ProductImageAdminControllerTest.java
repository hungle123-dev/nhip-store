package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.application.dto.ProductView;
import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.catalog.application.port.driving.AddImageUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveImageUseCase;
import com.fashionshop.catalog.application.port.driving.ReorderImagesUseCase;
import com.fashionshop.catalog.domain.TestImages;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of the image endpoints; use cases are mocked (their rules: *ServiceTest, domain tests). */
@WebMvcTest(ProductImageAdminController.class)
@Import(SecurityConfigTestAccess.class)
@WithMockUser(roles = "ADMIN")
class ProductImageAdminControllerTest {

    private static final UUID PRODUCT = UUID.randomUUID();
    private static final String IMAGES = "/api/v1/admin/products/" + PRODUCT + "/variants/NR-WHT/images";
    private static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    AddImageUseCase addImage;

    @MockitoBean
    ReorderImagesUseCase reorderImages;

    @MockitoBean
    RemoveImageUseCase removeImage;

    @Test
    void IMG01_passesTheFileAndAltOnAndAnswers201WithTheNewETag() throws Exception {
        given(addImage.execute(any())).willReturn(view(4));
        var file = new MockMultipartFile("file", "shoe.png", "image/png", TestImages.png());

        var result = mvc.post()
                .uri(IMAGES)
                .multipart()
                .file(file)
                .param("alt", "Mặt bên")
                .header(HttpHeaders.IF_MATCH, "\"3\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED).hasHeader(HttpHeaders.ETAG, "\"4\"");
        var command = ArgumentCaptor.forClass(AddImageCommand.class);
        verify(addImage).execute(command.capture());
        assertThat(command.getValue().expectedVersion()).isEqualTo(3);
        assertThat(command.getValue().code()).isEqualTo("NR-WHT");
        assertThat(command.getValue().alt()).isEqualTo("Mặt bên");
        assertThat(command.getValue().file().size()).isEqualTo(TestImages.png().length);
        try (var in = command.getValue().file().open()) {
            assertThat(in.readAllBytes()).isEqualTo(TestImages.png());
        }
    }

    @Test
    void IMG10_withoutIfMatchIs428() {
        var result = mvc.post()
                .uri(IMAGES)
                .multipart()
                .file(new MockMultipartFile("file", TestImages.png()))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(addImage);
    }

    @Test
    void IMG05_anAltLongerThan150CharactersIs400() {
        var result = mvc.post()
                .uri(IMAGES)
                .multipart()
                .file(new MockMultipartFile("file", TestImages.png()))
                .param("alt", "a".repeat(151))
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("alt");
        verifyNoInteractions(addImage);
    }

    @Test
    void IMG03_contentThatIsNotAnImageIs415WithItsCode() {
        given(addImage.execute(any()))
                .willThrow(new CatalogRuleViolationException(CatalogErrorCode.UNSUPPORTED_IMAGE, "no", Map.of()));

        var result = mvc.post()
                .uri(IMAGES)
                .multipart()
                .file(new MockMultipartFile("file", "shoe.png", "image/png", TestImages.html()))
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNSUPPORTED_IMAGE");
    }

    @Test
    void IMG06_passesTheOrderOnAndAnswers200WithTheNewETag() {
        given(reorderImages.execute(any())).willReturn(view(5));
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();

        var result = mvc.put()
                .uri(IMAGES + "/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"imageIds\":[\"" + first + "\",\"" + second + "\"]}")
                .header(HttpHeaders.IF_MATCH, "\"4\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.OK).hasHeader(HttpHeaders.ETAG, "\"5\"");
        verify(reorderImages).execute(new ReorderImagesCommand(PRODUCT, 4, "NR-WHT", List.of(first, second)));
    }

    @Test
    void IMG06_anOrderThatIsNotAPermutationIs422WithItsCode() {
        given(reorderImages.execute(any()))
                .willThrow(new CatalogRuleViolationException(CatalogErrorCode.INVALID_IMAGE_ORDER, "no", Map.of()));

        var result = mvc.put()
                .uri(IMAGES + "/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"imageIds\":[]}")
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_IMAGE_ORDER");
    }

    @Test
    void IMG06_anIdThatIsNotAUuidIs400() {
        var result = mvc.put()
                .uri(IMAGES + "/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"imageIds\":[\"first\"]}")
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(reorderImages);
    }

    @Test
    void IMG10_aReorderWithoutIfMatchIs428() {
        var result = mvc.put()
                .uri(IMAGES + "/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"imageIds\":[]}")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(reorderImages);
    }

    @Test
    void IMG08_passesTheImageOnAndAnswers204WithTheNewETag() {
        given(removeImage.execute(any())).willReturn(view(7));
        var image = UUID.randomUUID();

        var result = mvc.delete()
                .uri(IMAGES + "/" + image)
                .header(HttpHeaders.IF_MATCH, "\"6\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.NO_CONTENT).hasHeader(HttpHeaders.ETAG, "\"7\"");
        verify(removeImage).execute(new RemoveImageCommand(PRODUCT, 6, "NR-WHT", image));
    }

    @Test
    void IMG08_removingBelowTheMinimumIs422WithItsCode() {
        given(removeImage.execute(any()))
                .willThrow(new CatalogRuleViolationException(CatalogErrorCode.NOT_ENOUGH_IMAGES, "no", Map.of()));

        var result = mvc.delete()
                .uri(IMAGES + "/" + UUID.randomUUID())
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("NOT_ENOUGH_IMAGES");
    }

    @Test
    void IMG10_aRemovalWithoutIfMatchIs428() {
        var result = mvc.delete().uri(IMAGES + "/" + UUID.randomUUID()).exchange();

        assertThat(result).hasStatus(HttpStatus.PRECONDITION_REQUIRED);
        verifyNoInteractions(removeImage);
    }

    private static ProductView view(long version) {
        return new ProductView(
                PRODUCT,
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
                version,
                NOW,
                NOW);
    }
}
