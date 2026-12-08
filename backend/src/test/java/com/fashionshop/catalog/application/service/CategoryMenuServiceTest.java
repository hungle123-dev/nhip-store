package com.fashionshop.catalog.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.fashionshop.catalog.application.dto.CategoryNodeView;
import com.fashionshop.catalog.application.port.driven.CategoryMenuPort;
import com.fashionshop.catalog.application.port.driven.CategoryMenuPort.CategoryRow;
import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogItemNotFoundException;
import com.fashionshop.catalog.domain.model.Gender;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CategoryMenuServiceTest {

    private static final UUID SHOES = UUID.randomUUID();
    private static final UUID CLOTHES = UUID.randomUUID();

    private final CategoryMenuPort port = mock(CategoryMenuPort.class);
    private final CategoryMenuService service = new CategoryMenuService(port);

    /** Rows as the adapter gives them: in display order, types after their group or not. */
    @BeforeEach
    void tree() {
        given(port.categories())
                .willReturn(List.of(
                        row(SHOES, null, "giay", 1, Set.of()),
                        row(CLOTHES, null, "quan-ao", 2, Set.of()),
                        row(UUID.randomUUID(), SHOES, "giay/chay-bo", 1, Set.of(Gender.UNISEX)),
                        row(UUID.randomUUID(), SHOES, "giay/bong-da", 2, Set.of(Gender.KIDS)),
                        row(UUID.randomUUID(), CLOTHES, "quan-ao/ao-thun", 1, Set.of())));
    }

    @Test
    void NAV01_typesHangUnderTheirGroupInDisplayOrder() {
        var tree = service.getTree();

        assertThat(tree).extracting(CategoryNodeView::path).containsExactly("giay", "quan-ao");
        assertThat(tree.getFirst().children())
                .extracting(CategoryNodeView::path)
                .containsExactly("giay/chay-bo", "giay/bong-da");
        assertThat(tree.getFirst().children().getFirst().children()).isEmpty();
    }

    /** A type shows the menus of its products; a group, every menu one of its types shows under. */
    @Test
    void NAV02_eachNodeListsTheMenusThatShowIt() {
        var shoes = service.getTree().getFirst();

        assertThat(shoes.genders()).containsExactly("MEN", "WOMEN", "KIDS");
        assertThat(shoes.children().get(0).genders()).containsExactly("MEN", "WOMEN");
        assertThat(shoes.children().get(1).genders()).containsExactly("KIDS");
    }

    @Test
    void NAV02_aGroupWithNothingOnSaleIsInNoMenu() {
        var clothes = service.getTree().get(1);

        assertThat(clothes.genders()).isEmpty();
        assertThat(clothes.children().getFirst().genders()).isEmpty();
    }

    @Test
    void NAV01_aGroupIsFoundWithItsTypesAndATypeByItsFullPath() {
        assertThat(service.getCategory("giay").children()).hasSize(2);
        assertThat(service.getCategory("giay/bong-da").genders()).containsExactly("KIDS");
    }

    /** A type's own slug without its group is not a path; nor is a type under another group. */
    @Test
    void NAV04_aPathThatIsNotInTheTreeIs404() {
        for (var path : List.of("giay/khong-co", "chay-bo", "quan-ao/chay-bo", "GIAY", "")) {
            assertThatThrownBy(() -> service.getCategory(path))
                    .as(path)
                    .isInstanceOfSatisfying(
                            CatalogItemNotFoundException.class,
                            e -> assertThat(e.errorCode()).isEqualTo(CatalogErrorCode.CATEGORY_PATH_NOT_FOUND));
        }
    }

    private static CategoryRow row(UUID id, UUID parent, String path, int order, Set<Gender> onSaleFor) {
        return new CategoryRow(id, parent, path, path, order, onSaleFor);
    }
}
