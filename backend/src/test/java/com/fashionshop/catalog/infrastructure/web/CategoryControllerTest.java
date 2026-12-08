package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fashionshop.catalog.application.dto.CategoryNodeView;
import com.fashionshop.catalog.application.port.driving.CategoryMenuUseCase;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.shared.security.SecurityConfigTestAccess;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The HTTP contract of the category menu, asked with no credentials; the use case is mocked. */
@WebMvcTest(CategoryController.class)
@Import(SecurityConfigTestAccess.class)
class CategoryControllerTest {

    private static final CategoryNodeView RUNNING =
            new CategoryNodeView("giay/chay-bo", "Chạy bộ", 1, List.of("MEN", "WOMEN"), List.of());
    private static final CategoryNodeView SHOES =
            new CategoryNodeView("giay", "Giày", 1, List.of("MEN", "WOMEN"), List.of(RUNNING));

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    CategoryMenuUseCase menu;

    @Test
    void NAV01_answersTheTreeToAGuestAndLetsBrowsersKeepItAMinute() {
        given(menu.getTree()).willReturn(List.of(SHOES));

        var result = mvc.get().uri("/api/v1/categories").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.groups[0].path").isEqualTo("giay");
        assertThat(result).bodyJson().extractingPath("$.groups[0].sortOrder").isEqualTo(1);
        assertThat(result)
                .bodyJson()
                .extractingPath("$.groups[0].children[0].name")
                .isEqualTo("Chạy bộ");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.groups[0].children[0].genders")
                .isEqualTo(List.of("MEN", "WOMEN"));
        assertThat(result.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("max-age=60, public");
    }

    /** The two URL segments make one path. */
    @Test
    void NAV01_aTypeIsAskedForByGroupAndType() {
        given(menu.getCategory("giay/chay-bo")).willReturn(RUNNING);

        var result = mvc.get().uri("/api/v1/categories/giay/chay-bo").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.path").isEqualTo("giay/chay-bo");
    }

    @Test
    void NAV04_anUnknownPathIs404() {
        given(menu.getCategory("giay/khong-co")).willThrow(CatalogItemNotFoundException.category("giay/khong-co"));

        var result = mvc.get().uri("/api/v1/categories/giay/khong-co").exchange();

        assertThat(result).hasStatus(404);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("CATEGORY_PATH_NOT_FOUND");
    }
}
