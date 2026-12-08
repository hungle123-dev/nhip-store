package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * NAV-01, NAV-02, NAV-04 over real HTTP and PostgreSQL, asked by a guest. Each test puts its products in a type
 * no other test uses, since the database is shared by the whole run.
 */
@IntegrationTest
class CategoryApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient guest;
    private final RestClient admin;

    @Autowired
    JdbcClient jdbc;

    CategoryApiIT(@Value("${local.server.port}") int port) {
        var base = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/v1")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        this.guest = base.build();
        this.admin = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.ADMIN_USER, IntegrationTest.ADMIN_PASSWORD))
                .build();
    }

    /** The seeded tree (V202612041701), groups and types in their display order. */
    @Test
    void NAV01_theTreeHasEveryGroupWithItsTypesInOrder() {
        var response = guest.get().uri("/categories").retrieve().toEntity(String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        var groups = json(response).at("/groups");
        assertThat(paths(groups)).containsExactly("giay", "quan-ao", "phu-kien");
        assertThat(paths(groups.at("/0/children")))
                .containsExactly("giay/chay-bo", "giay/bong-da", "giay/bong-ro", "giay/tap-luyen", "giay/phong-cach");
        assertThat(groups.at("/0/children/0/name").asString()).isEqualTo("Chạy bộ");
        assertThat(groups.at("/0/children/0/sortOrder").asInt()).isEqualTo(1);
    }

    /**
     * Only products on sale count: a draft or archived product for kids does not put the type in the kids menu,
     * while a unisex one on sale puts it, and its group, in both men's and women's.
     */
    @Test
    void NAV02_aTypeIsInTheMenusOfItsProductsOnSale() {
        assertThat(genders("phu-kien/gang-tay")).isEmpty();

        newProduct("phu-kien/gang-tay", "UNISEX", "ACTIVE");
        newProduct("phu-kien/gang-tay", "KIDS", "DRAFT");
        newProduct("phu-kien/gang-tay", "KIDS", "ARCHIVED");

        assertThat(genders("phu-kien/gang-tay")).containsExactly("MEN", "WOMEN");
        assertThat(genders("phu-kien")).contains("MEN", "WOMEN");
    }

    @Test
    void NAV02_aTypeLeavesTheMenuWhenItsLastProductStopsSelling() {
        var product = newProduct("phu-kien/binh-nuoc", "KIDS", "ACTIVE");
        assertThat(genders("phu-kien/binh-nuoc")).containsExactly("KIDS");

        setStatus(product, "ARCHIVED");

        assertThat(genders("phu-kien/binh-nuoc")).isEmpty();
    }

    @Test
    void NAV04_aPathThatDoesNotExistIs404() {
        for (var path : List.of("khong-co", "giay/khong-co", "chay-bo/giay", "quan-ao/chay-bo")) {
            var response = guest.get().uri("/categories/" + path).retrieve().toEntity(String.class);

            assertThat(response.getStatusCode().value()).as(path).isEqualTo(404);
            assertThat(json(response).at("/code").asString()).isEqualTo("CATEGORY_PATH_NOT_FOUND");
        }
    }

    private List<String> genders(String path) {
        var response = guest.get().uri("/categories/" + path).retrieve().toEntity(String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        var genders = new ArrayList<String>();
        json(response).at("/genders").forEach(gender -> genders.add(gender.asString()));
        return genders;
    }

    /**
     * A product made through the admin API, its status then set in the database: publishing for real needs
     * colourways, sizes and images (CAT-20), which is not what is tested here.
     */
    private String newProduct(String category, String gender, String status) {
        var product = json(admin.post()
                        .uri("/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"slug": "cat-%s", "name": "Sản phẩm thử", "description": "", "material": "Vải",
                                 "care": "Giặt tay", "category": "%s", "gender": "%s"}
                                """.formatted(UUID.randomUUID(), category, gender))
                        .retrieve()
                        .toEntity(String.class))
                .at("/id")
                .asString();
        setStatus(product, status);
        return product;
    }

    private void setStatus(String product, String status) {
        var publishedAt = "DRAFT".equals(status) ? null : OffsetDateTime.parse("2026-12-01T00:00Z");
        jdbc.sql("UPDATE catalog.products SET status = ?, first_published_at = ? WHERE id = ?::uuid")
                .params(status, publishedAt, product)
                .update();
    }

    private static List<String> paths(JsonNode nodes) {
        var paths = new ArrayList<String>();
        nodes.forEach(node -> paths.add(node.at("/path").asString()));
        return paths;
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }
}
