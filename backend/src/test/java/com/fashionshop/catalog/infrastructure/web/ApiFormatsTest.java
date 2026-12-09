package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.catalog.domain.model.ProductImage;
import com.fashionshop.catalog.domain.valueobject.CategoryPath;
import com.fashionshop.catalog.domain.valueobject.SizeLabel;
import com.fashionshop.catalog.domain.valueobject.SkuSpec;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * The web layer repeats formats and enum values instead of importing the domain. This test is the
 * price of that separation: it fails the build the moment the two drift apart.
 */
class ApiFormatsTest {

    @Test
    void apiFormatsMatchTheDomainValueObjects() {
        assertThat(ApiFormats.SLUG).isEqualTo(Slug.PATTERN);
        assertThat(ApiFormats.SLUG_MAX).isEqualTo(Slug.MAX_LENGTH);
        assertThat(ApiFormats.CATEGORY_PATH).isEqualTo(CategoryPath.PATTERN);
        assertThat(ApiFormats.VARIANT_CODE).isEqualTo(VariantCode.PATTERN);
        assertThat(ApiFormats.VARIANT_CODE_MAX).isEqualTo(VariantCode.MAX_LENGTH);
        assertThat(ApiFormats.SIZE).isEqualTo(SizeLabel.PATTERN);
        assertThat(ApiFormats.GTIN).isEqualTo(SkuSpec.GTIN_PATTERN);
        assertThat(ApiFormats.ALT_MAX).isEqualTo(ProductImage.MAX_ALT_LENGTH);
    }

    @Test
    void apiEnumsListTheSameValuesAsTheDomain() {
        assertThat(names(ApiGender.values())).isEqualTo(names(com.fashionshop.catalog.domain.model.Gender.values()));
        assertThat(names(ApiColorFamily.values()))
                .isEqualTo(names(com.fashionshop.catalog.domain.model.ColorFamily.values()));
        assertThat(names(ApiProductStatus.values()))
                .isEqualTo(names(com.fashionshop.catalog.domain.model.ProductStatus.values()));
        assertThat(names(ApiImageRole.values()))
                .isEqualTo(names(com.fashionshop.catalog.domain.model.ImageRole.values()));
    }

    private static String[] names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toArray(String[]::new);
    }
}
