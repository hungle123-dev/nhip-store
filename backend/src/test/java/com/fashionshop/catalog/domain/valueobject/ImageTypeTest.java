package com.fashionshop.catalog.domain.valueobject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.catalog.domain.TestImages;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ImageTypeTest {

    @Test
    void IMG03_recognisesTheThreeAcceptedFormatsByTheirFirstBytes() {
        assertThat(ImageType.detect(TestImages.jpeg())).isEqualTo(ImageType.JPEG);
        assertThat(ImageType.detect(TestImages.png())).isEqualTo(ImageType.PNG);
        assertThat(ImageType.detect(TestImages.webp())).isEqualTo(ImageType.WEBP);
    }

    /** An allowlist: GIF, SVG, HTML, a RIFF file that is audio, an empty or cut-off file are all refused. */
    @ParameterizedTest
    @ValueSource(
            strings = {"GIF89a....", "<svg xmlns=\"http://www.w3.org/2000/svg\">", "RIFF$...WAVEfmt ", "", "\u0089PN"})
    void IMG03_anythingElseIsRefused(String content) {
        var bytes = content.getBytes(StandardCharsets.ISO_8859_1);

        assertThatThrownBy(() -> ImageType.detect(bytes))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.UNSUPPORTED_IMAGE));
    }

    @Test
    void IMG03_aScriptPageIsRefusedWhateverItClaimsToBe() {
        assertThatThrownBy(() -> ImageType.detect(TestImages.html()))
                .isInstanceOfSatisfying(
                        CatalogException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.UNSUPPORTED_IMAGE));
    }
}
