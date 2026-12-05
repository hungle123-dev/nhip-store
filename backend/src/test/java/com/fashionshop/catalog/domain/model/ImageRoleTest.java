package com.fashionshop.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ImageRoleTest {

    @Test
    void IMG07_theFirstImageIsMainTheSecondHoverAndTheRestGallery() {
        assertThat(ImageRole.at(0)).isEqualTo(ImageRole.MAIN);
        assertThat(ImageRole.at(1)).isEqualTo(ImageRole.HOVER);
        assertThat(ImageRole.at(2)).isEqualTo(ImageRole.GALLERY);
        assertThat(ImageRole.at(7)).isEqualTo(ImageRole.GALLERY);
    }

    @Test
    void aNegativePositionIsAProgrammingError() {
        assertThatThrownBy(() -> ImageRole.at(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
