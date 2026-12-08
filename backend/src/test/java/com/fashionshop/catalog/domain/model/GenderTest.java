package com.fashionshop.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** NAV-02: which menus show a product, from who it is made for (ADR-0008). */
class GenderTest {

    @Test
    void NAV02_aUnisexProductIsListedUnderMenAndWomenButNotKids() {
        assertThat(Gender.UNISEX.menus()).containsExactlyInAnyOrder(Gender.MEN, Gender.WOMEN);
    }

    @Test
    void NAV02_anyOtherProductIsListedUnderItsOwnMenuOnly() {
        assertThat(Gender.MEN.menus()).containsExactly(Gender.MEN);
        assertThat(Gender.WOMEN.menus()).containsExactly(Gender.WOMEN);
        assertThat(Gender.KIDS.menus()).containsExactly(Gender.KIDS);
    }

    @Test
    void NAV02_thereIsNoUnisexMenu() {
        assertThat(Gender.MENUS).containsExactly(Gender.MEN, Gender.WOMEN, Gender.KIDS);
    }
}
