package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** INV-11, INV-12 over real HTTP and PostgreSQL, asked by a guest: no credentials on {@link #guest}. */
@IntegrationTest
class AvailabilityApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient guest;
    private final RestClient admin;

    @Autowired
    JdbcClient jdbc;

    AvailabilityApiIT(@Value("${local.server.port}") int port) {
        var base = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/v1")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        this.guest = base.build();
        this.admin = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.ADMIN_USER, IntegrationTest.ADMIN_PASSWORD))
                .build();
    }

    /**
     * Sizes come in size order, not the order they were added. 42 has 5 on hand but 2 reserved, so 3 can be
     * bought: low, which shows the status follows what is available, not what is on hand.
     */
    @Test
    void INV11_aGuestSeesAStatusPerSizeInSizeOrder() {
        var variant = newVariant("ACTIVE", 42, 43, 41);
        receive(variant + "-41", 4);
        receive(variant + "-42", 5);
        reserve(variant + "-42", 2);

        var response = availability(variant);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        var body = json(response);
        assertThat(body.at("/variantCode").asString()).isEqualTo(variant);
        assertThat(sizes(body)).containsExactly("41 IN_STOCK", "42 LOW_STOCK", "43 OUT_OF_STOCK");
    }

    /** INV-12 and G8.05 7: the count stays on the server, whatever the status. */
    @Test
    void INV12_theAnswerCarriesNoCount() {
        var variant = newVariant("ACTIVE", 42);
        receive(variant + "-42", 50);

        var size = json(availability(variant)).at("/sizes/0");

        assertThat(size.propertyNames()).containsExactlyInAnyOrder("skuCode", "size", "status");
        assertThat(size.at("/skuCode").asString()).isEqualTo(variant + "-42");
    }

    /** No cache in between: a receipt shows on the very next read, and nobody may keep the answer. */
    @Test
    void INV12_aReceiptShowsOnTheNextReadAndTheAnswerIsNotStored() {
        var variant = newVariant("ACTIVE", 42);
        assertThat(sizes(json(availability(variant)))).containsExactly("42 OUT_OF_STOCK");

        receive(variant + "-42", 1);
        var response = availability(variant);

        assertThat(sizes(json(response))).containsExactly("42 LOW_STOCK");
        assertThat(response.getHeaders().getCacheControl()).contains("no-store");
    }

    /** A colourway the shop does not show is not told apart from one that does not exist. */
    @Test
    void INV11_unknownDraftAndArchivedColourwaysAre404() {
        var draft = newVariant("DRAFT", 42);
        var archived = newVariant("ARCHIVED", 42);
        receive(archived + "-42", 3);

        for (var code : List.of("NOPE-WHT", draft, archived)) {
            var response = availability(code);
            assertThat(response.getStatusCode().value()).as(code).isEqualTo(404);
            assertThat(json(response).at("/code").asString()).isEqualTo("VARIANT_NOT_FOUND");
        }
    }

    private ResponseEntity<String> availability(String variant) {
        return guest.get()
                .uri("/variants/" + variant + "/availability")
                .retrieve()
                .toEntity(String.class);
    }

    private static List<String> sizes(JsonNode body) {
        var sizes = new ArrayList<String>();
        body.at("/sizes")
                .forEach(size -> sizes.add(
                        size.at("/size").asString() + " " + size.at("/status").asString()));
        return sizes;
    }

    /**
     * A product with one colourway and the given sizes, made through the catalog API. The status is then set in
     * the database: publishing for real needs images and every field (CAT-20), which is not what is tested here.
     */
    private String newVariant(String status, int... sizes) {
        var product = json(admin.post()
                        .uri("/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"slug": "av-%s", "name": "Giày chạy bộ Nhịp Run", "description": "", "material": "Lưới",
                                 "care": "Giặt tay", "category": "giay/chay-bo", "gender": "UNISEX"}
                                """.formatted(UUID.randomUUID()))
                        .retrieve()
                        .toEntity(String.class))
                .at("/id")
                .asString();
        var code = "AV" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT) + "-WHT";
        admin.post()
                .uri("/admin/products/" + product + "/variants")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .body("""
                        {"code": "%s", "colorName": "Trắng", "colorFamily": "WHITE", "price": {"listPrice": 2900000}}
                        """.formatted(code))
                .retrieve()
                .toEntity(String.class);
        for (var i = 0; i < sizes.length; i++) {
            var added = admin.post()
                    .uri("/admin/products/" + product + "/variants/" + code + "/skus")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.IF_MATCH, "\"" + (i + 1) + "\"")
                    .body("""
                            {"size": "%d", "sizeOrder": %d}
                            """.formatted(sizes[i], sizes[i]))
                    .retrieve()
                    .toEntity(String.class);
            assertThat(added.getStatusCode().value()).isEqualTo(201);
        }
        var publishedAt = "DRAFT".equals(status) ? null : OffsetDateTime.parse("2026-12-01T00:00Z");
        jdbc.sql("UPDATE catalog.products SET status = ?, first_published_at = ? WHERE id = ?::uuid")
                .params(status, publishedAt, product)
                .update();
        return code;
    }

    private void receive(String sku, int quantity) {
        var response = admin.post()
                .uri("/admin/stock/" + sku + "/movements")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body("""
                        {"change": %d, "reason": "RECEIPT"}
                        """.formatted(quantity))
                .retrieve()
                .toEntity(String.class);
        assertThat(response.getStatusCode().is2xxSuccessful())
                .as(response.getBody())
                .isTrue();
    }

    /** Reservations come with orders (M3); until then the row is set directly. */
    private void reserve(String sku, int reserved) {
        jdbc.sql(
                        "UPDATE inventory.stock_items SET reserved = ? WHERE sku_id = (SELECT id FROM catalog.skus WHERE code = ?)")
                .params(reserved, sku)
                .update();
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }
}
