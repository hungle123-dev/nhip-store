package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.IntegrationTest;
import com.fashionshop.catalog.domain.TestImages;
import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** CAT-19, CAT-20, CAT-22 over real HTTP and a real database. */
@IntegrationTest
class ProductPublishApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient admin;
    private final RestClient staff;

    @Autowired
    JdbcClient jdbc;

    ProductPublishApiIT(@Value("${local.server.port}") int port) {
        var base = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/v1/admin/products")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        this.admin = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.ADMIN_USER, IntegrationTest.ADMIN_PASSWORD))
                .build();
        this.staff = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.STAFF_USER, IntegrationTest.STAFF_PASSWORD))
                .build();
    }

    @Test
    void CAT19_aCompleteProductGoesOnSaleWithANewETag() {
        var product = completeProduct();

        var response = publish(admin, product.id(), "\"5\"");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getETag()).isEqualTo("\"6\"");
        assertThat(json(response).at("/status").asString()).isEqualTo("ACTIVE");
        assertThat(json(response).at("/firstPublishedAt").asString()).isNotBlank();
    }

    @Test
    void CAT20_anIncompleteProductIs422ListingEachGapAndStaysADraft() {
        var id = create("");
        var code = addColourway(id);

        var response = publish(admin, id, "\"1\"");

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        var body = json(response);
        assertThat(body.at("/code").asString()).isEqualTo("NOT_PUBLISHABLE");
        assertThat(body.at("/arguments/product").valueStream().map(JsonNode::asString))
                .containsExactly("NO_DESCRIPTION");
        assertThat(body.at("/arguments/variants/" + code).valueStream().map(JsonNode::asString))
                .containsExactly("NO_SIZE", "NOT_ENOUGH_IMAGES");
        assertThat(body.at("/arguments/minImages").asInt()).isEqualTo(3);
        assertThat(status(id)).isEqualTo("DRAFT");
    }

    /** Not a silent no-op: the admin's screen is out of date and they should know (CAT-22). */
    @Test
    void CAT22_publishingAProductAlreadyOnSaleIs422() {
        var product = completeProduct();
        publish(admin, product.id(), "\"5\"");

        var again = publish(admin, product.id(), "\"6\"");

        assertThat(again.getStatusCode().value()).isEqualTo(422);
        assertThat(json(again).at("/code").asString()).isEqualTo("INVALID_STATUS_CHANGE");
        assertThat(json(again).at("/arguments/from").asString()).isEqualTo("ACTIVE");
    }

    @Test
    void CAT19_publishingNeedsTheCurrentETag() {
        var product = completeProduct();

        assertThat(publish(admin, product.id(), null).getStatusCode().value()).isEqualTo(428);
        assertThat(publish(admin, product.id(), "\"4\"").getStatusCode().value())
                .isEqualTo(412);
        assertThat(status(product.id())).isEqualTo("DRAFT");
    }

    @Test
    void BR54_staffCannotPublish() {
        var product = completeProduct();

        assertThat(publish(staff, product.id(), "\"5\"").getStatusCode().value())
                .isEqualTo(403);
        assertThat(status(product.id())).isEqualTo("DRAFT");
    }

    /** The table keeps the rule even for SQL written by hand: on sale means published at some time. */
    @Test
    void CAT19_theDatabaseRefusesAProductOnSaleWithoutAFirstPublishingTime() {
        var id = create("Đệm êm.");

        assertThatThrownBy(() -> jdbc.sql("UPDATE catalog.products SET status = 'ACTIVE' WHERE id = ?")
                        .param(UUID.fromString(id))
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_products_first_published_at");
    }

    /** Description, one colourway with a size and three images: version 5. */
    private Product completeProduct() {
        var id = create("Đệm êm cho chạy dài.");
        var code = addColourway(id);
        admin.post()
                .uri("/" + id + "/variants/" + code + "/skus")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"1\"")
                .body("""
                        {"size": "42", "sizeOrder": 42}
                        """)
                .retrieve()
                .toEntity(String.class);
        for (int version = 2; version <= 4; version++) {
            var parts = new LinkedMultiValueMap<String, Object>();
            parts.add("file", new ByteArrayResource(TestImages.png()) {
                @Override
                public String getFilename() {
                    return "shoe.png";
                }
            });
            admin.post()
                    .uri("/" + id + "/variants/" + code + "/images")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .header(HttpHeaders.IF_MATCH, "\"" + version + "\"")
                    .body(parts)
                    .retrieve()
                    .toEntity(String.class);
        }
        return new Product(id, code);
    }

    private String create(String description) {
        var created = admin.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"slug": "pub-%s", "name": "Giày chạy bộ Nhịp Run", "description": "%s", "material": "Lưới",
                         "care": "Giặt tay", "category": "giay/chay-bo", "gender": "UNISEX"}
                        """.formatted(UUID.randomUUID(), description))
                .retrieve()
                .toEntity(String.class);
        return json(created).at("/id").asString();
    }

    /** A white colourway without sizes or images: version 1. */
    private String addColourway(String id) {
        var code = "PB" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT) + "-WHT";
        admin.post()
                .uri("/" + id + "/variants")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .body("""
                        {"code": "%s", "colorName": "Trắng", "colorFamily": "WHITE", "price": {"listPrice": 2900000}}
                        """.formatted(code))
                .retrieve()
                .toEntity(String.class);
        return code;
    }

    private static ResponseEntity<String> publish(RestClient client, String id, @Nullable String ifMatch) {
        var request = client.post().uri("/" + id + "/publish");
        if (ifMatch != null) {
            request.header(HttpHeaders.IF_MATCH, ifMatch);
        }
        return request.retrieve().toEntity(String.class);
    }

    private String status(String id) {
        return json(admin.get().uri("/" + id).retrieve().toEntity(String.class))
                .at("/status")
                .asString();
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }

    private record Product(String id, String code) {}
}
