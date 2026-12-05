package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.IntegrationTest;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** US-22 end to end over real HTTP: security, JSON, transactions, Flyway schema and ETags together. */
@IntegrationTest
class ProductAdminApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient admin;
    private final RestClient staff;
    private final RestClient anonymous;

    ProductAdminApiIT(@Value("${local.server.port}") int port) {
        var base = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/v1/admin/products")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        this.anonymous = base.build();
        this.admin = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.ADMIN_USER, IntegrationTest.ADMIN_PASSWORD))
                .build();
        this.staff = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.STAFF_USER, IntegrationTest.STAFF_PASSWORD))
                .build();
    }

    @Test
    void US22_adminBuildsAProductStepByStepWithETags() {
        var slug = "it-" + UUID.randomUUID();
        var code = "IT" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT) + "-WHT";

        var created =
                admin.post().body(productBody(slug, "giay/chay-bo")).retrieve().toEntity(String.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getHeaders().getETag()).isEqualTo("\"0\"");
        var location = created.getHeaders().getLocation();
        assertThat(location).isNotNull();
        var product = location.getPath().replace("/api/v1/admin/products", "");

        var withVariant = send(admin.post().uri(product + "/variants"), "\"0\"", """
                {"code": "%s", "colorName": "Trắng", "colorFamily": "WHITE", "price": {"listPrice": 2900000}}
                """.formatted(code));
        assertThat(withVariant.getStatusCode().value()).isEqualTo(201);
        assertThat(withVariant.getHeaders().getETag()).isEqualTo("\"1\"");

        var withSize = send(admin.post().uri(product + "/variants/" + code + "/skus"), "\"1\"", """
                {"size": "42", "sizeOrder": 42}
                """);
        assertThat(withSize.getHeaders().getETag()).isEqualTo("\"2\"");

        var onSale = send(admin.put().uri(product + "/variants/" + code + "/price"), "\"2\"", """
                {"listPrice": 2900000, "salePrice": 2030000}
                """);
        assertThat(onSale.getHeaders().getETag()).isEqualTo("\"3\"");
        var price = json(onSale).at("/variants/0/price");
        assertThat(price.at("/currentPrice/amount").asLong()).isEqualTo(2_030_000);
        assertThat(price.at("/discountPercent").asInt()).isEqualTo(30);
        assertThat(json(onSale).at("/variants/0/skus/0/code").asString()).isEqualTo(code + "-42");

        var stale = send(admin.put().uri(product + "/variants/" + code + "/price"), "\"2\"", """
                {"listPrice": 2500000}
                """);
        assertThat(stale.getStatusCode().value()).isEqualTo(412);

        var saleAboveList = send(admin.put().uri(product + "/variants/" + code + "/price"), "\"3\"", """
                {"listPrice": 2900000, "salePrice": 3000000}
                """);
        assertThat(saleAboveList.getStatusCode().value()).isEqualTo(422);
        assertThat(json(saleAboveList).at("/code").asString()).isEqualTo("INVALID_PRICE");

        var malformedCode = send(admin.put().uri(product + "/variants/not-a-code/price"), "\"3\"", """
                {"listPrice": 2500000}
                """);
        assertThat(json(malformedCode).at("/code").asString()).isEqualTo("VARIANT_NOT_FOUND");

        var current = admin.get().uri(product).retrieve().toEntity(String.class);
        assertThat(current.getHeaders().getETag()).isEqualTo("\"3\"");
        assertThat(json(current).at("/variants/0/price/listPrice/amount").asLong())
                .isEqualTo(2_900_000);
    }

    @Test
    void anonymousCallerIs401() {
        var response = anonymous
                .post()
                .body(productBody("anon-" + UUID.randomUUID(), "giay/chay-bo"))
                .retrieve()
                .toEntity(String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    /** CAT-27: STAFF looks products up (SKU codes for receiving stock) but sees them exactly as ADMIN does. */
    @Test
    void BR54_staffCanReadAProduct() {
        var created = admin.post()
                .body(productBody("staff-" + UUID.randomUUID(), "giay/chay-bo"))
                .retrieve()
                .toEntity(String.class);
        var location = created.getHeaders().getLocation();
        assertThat(location).isNotNull();

        var product = location.getPath().replace("/api/v1/admin/products", "");

        var read = staff.get().uri(product).retrieve().toEntity(String.class);

        assertThat(read.getStatusCode().value()).isEqualTo(200);
        assertThat(read.getHeaders().getETag()).isEqualTo("\"0\"");
    }

    /** CAT-27 for the list (CAT-24): over real HTTP, through security, JSON and the SQL behind it. */
    @Test
    void BR54_staffCanListProducts() {
        var slug = "list-" + UUID.randomUUID();
        admin.post().body(productBody(slug, "giay/chay-bo")).retrieve().toBodilessEntity();

        var list = staff.get().uri("?q=" + slug).retrieve().toEntity(String.class);

        assertThat(list.getStatusCode().value()).isEqualTo(200);
        assertThat(json(list).at("/items/0/slug").asString()).isEqualTo(slug);
        assertThat(json(list).at("/page/totalItems").asLong()).isEqualTo(1);
    }

    /** CAT-26: the URL rule lets STAFF into the admin API; the use case is what says no. */
    @Test
    void BR54_staffCannotChangeAProduct() {
        var slug = "staff-" + UUID.randomUUID();

        var refused =
                staff.post().body(productBody(slug, "giay/chay-bo")).retrieve().toEntity(String.class);

        assertThat(refused.getStatusCode().value()).isEqualTo(403);
        assertThat(json(refused).at("/code").asString()).isEqualTo("FORBIDDEN");
        var retried =
                admin.post().body(productBody(slug, "giay/chay-bo")).retrieve().toEntity(String.class);
        assertThat(retried.getStatusCode().value())
                .as("nothing was saved, so the slug is still free")
                .isEqualTo(201);
    }

    @Test
    void secondProductWithTheSameSlugIs409() {
        var slug = "dup-" + UUID.randomUUID();
        admin.post().body(productBody(slug, "giay/chay-bo")).retrieve().toBodilessEntity();

        var again =
                admin.post().body(productBody(slug, "giay/chay-bo")).retrieve().toEntity(String.class);

        assertThat(again.getStatusCode().value()).isEqualTo(409);
        assertThat(json(again).at("/code").asString()).isEqualTo("SLUG_TAKEN");
    }

    @Test
    void categoryMustBeAnExistingType() {
        var unknown = admin.post()
                .body(productBody("cat-" + UUID.randomUUID(), "giay/truot-bang"))
                .retrieve()
                .toEntity(String.class);
        var group = admin.post()
                .body(productBody("cat-" + UUID.randomUUID(), "giay"))
                .retrieve()
                .toEntity(String.class);

        assertThat(unknown.getStatusCode().value()).isEqualTo(422);
        assertThat(json(unknown).at("/code").asString()).isEqualTo("CATEGORY_NOT_FOUND");
        assertThat(json(group).at("/code").asString()).isEqualTo("CATEGORY_NOT_LEAF");
    }

    private static ResponseEntity<String> send(RestClient.RequestBodySpec request, String ifMatch, String body) {
        return request.header(HttpHeaders.IF_MATCH, ifMatch)
                .body(body)
                .retrieve()
                .toEntity(String.class);
    }

    private static String productBody(String slug, String category) {
        return """
                {"slug": "%s", "name": "Giày chạy bộ Nhịp Run", "description": "Đệm êm.", "material": "Lưới",
                 "care": "Giặt tay", "category": "%s", "gender": "UNISEX", "maxQuantityPerOrder": 2}
                """.formatted(slug, category);
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }
}
