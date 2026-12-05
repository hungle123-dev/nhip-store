package com.fashionshop.catalog.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fashionshop.IntegrationTest;
import com.fashionshop.TestcontainersConfiguration;
import com.fashionshop.catalog.domain.TestImages;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import software.amazon.awssdk.services.s3.S3Client;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** IMG-01 → IMG-10 over real HTTP, with the files landing in an S3 API (S3Mock). */
@IntegrationTest
class ProductImageApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int FIVE_MB = 5 * 1024 * 1024;

    private final RestClient admin;
    private final RestClient staff;

    @Autowired
    S3Client s3;

    @Autowired
    JdbcClient jdbc;

    ProductImageApiIT(@Value("${local.server.port}") int port) {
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
    void IMG01_imagesGoLastAndTheStorefrontCanLoadTheOriginal() throws Exception {
        var colourway = newColourway();

        var first = upload(admin, colourway, "\"1\"", TestImages.png(), "shoe.png", null);
        var second = upload(admin, colourway, "\"2\"", TestImages.webp(), "side.webp", "Mặt bên");

        assertThat(first.getStatusCode().value()).isEqualTo(201);
        assertThat(second.getHeaders().getETag()).isEqualTo("\"3\"");
        var images = json(second).at("/variants/0/images");
        assertThat(images).hasSize(2);
        assertThat(images.at("/0/alt").asString()).isEqualTo("Giày chạy bộ Nhịp Run – Trắng");
        assertThat(images.at("/1/alt").asString()).isEqualTo("Mặt bên");
        assertThat(images.at("/1/url").asString()).endsWith(".webp");

        // IMG-09: the URL works as is, with the type taken from the content and a year of caching
        var file = HttpClient.newHttpClient()
                .send(
                        HttpRequest.newBuilder(URI.create(images.at("/0/url").asString()))
                                .build(),
                        HttpResponse.BodyHandlers.ofByteArray());
        assertThat(file.statusCode()).isEqualTo(200);
        assertThat(file.body()).isEqualTo(TestImages.png());
        assertThat(file.headers().firstValue("Content-Type")).hasValue("image/png");
        assertThat(file.headers().firstValue("Cache-Control")).hasValue("public, max-age=31536000, immutable");
    }

    @Test
    void IMG02_aFileOver5MbIs413AndNothingIsStored() {
        var colourway = newColourway();
        var tooBig = Arrays.copyOf(TestImages.png(), FIVE_MB + 1024);

        var response = upload(admin, colourway, "\"1\"", tooBig, "huge.png", null);

        assertThat(response.getStatusCode().value()).isEqualTo(413);
        assertThat(storedFiles(colourway)).isZero();
    }

    @Test
    void IMG03_aPageDisguisedAsAPngIs415AndNothingIsStored() {
        var colourway = newColourway();

        var response = upload(admin, colourway, "\"1\"", TestImages.html(), "cat.png", null);

        assertThat(response.getStatusCode().value()).isEqualTo(415);
        assertThat(json(response).at("/code").asString()).isEqualTo("UNSUPPORTED_IMAGE");
        assertThat(storedFiles(colourway)).isZero();
    }

    @Test
    void IMG10_anUploadAgainstAnOutdatedETagIs412AndNothingIsStored() {
        var colourway = newColourway();

        var response = upload(admin, colourway, "\"0\"", TestImages.jpeg(), "shoe.jpg", null);

        assertThat(response.getStatusCode().value()).isEqualTo(412);
        assertThat(storedFiles(colourway)).isZero();
    }

    @Test
    void BR54_staffCannotAddImages() {
        var colourway = newColourway();

        var response = upload(staff, colourway, "\"1\"", TestImages.png(), "shoe.png", null);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(storedFiles(colourway)).isZero();
    }

    /** The swap runs into the unique (variant, position) only if that check is not deferred to commit. */
    @Test
    void IMG06_aNewOrderIsSavedAndTheRolesFollowIt() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = reorder(admin, colourway, "\"4\"", List.of(ids.get(2), ids.get(0), ids.get(1)));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getETag()).isEqualTo("\"5\"");
        var images = json(admin.get()
                        .uri("/" + colourway.productId())
                        .retrieve()
                        .toEntity(String.class))
                .at("/variants/0/images");
        assertThat(images.findValuesAsString("id")).containsExactly(ids.get(2), ids.get(0), ids.get(1));
        assertThat(images.findValuesAsString("role")).containsExactly("MAIN", "HOVER", "GALLERY");
    }

    @Test
    void IMG06_theCurrentOrderAgainKeepsTheETag() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = reorder(admin, colourway, "\"4\"", ids);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getETag()).isEqualTo("\"4\"");
    }

    @Test
    void IMG06_anOrderMissingAnImageIs422AndTheETagStays() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = reorder(admin, colourway, "\"4\"", List.of(ids.get(1), ids.get(0)));

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(json(response).at("/code").asString()).isEqualTo("INVALID_IMAGE_ORDER");
        assertThat(reorder(admin, colourway, "\"4\"", ids).getHeaders().getETag())
                .isEqualTo("\"4\"");
    }

    @Test
    void IMG10_aReorderAgainstAnOutdatedETagIs412() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = reorder(admin, colourway, "\"3\"", List.of(ids.get(1), ids.get(0), ids.get(2)));

        assertThat(response.getStatusCode().value()).isEqualTo(412);
    }

    @Test
    void BR54_staffCannotReorderImages() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = reorder(staff, colourway, "\"4\"", List.of(ids.get(1), ids.get(0), ids.get(2)));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    /**
     * The file goes after the commit, on another thread (ADR-0004), hence the wait. The hover image moves up
     * to become the main one (IMG-07).
     */
    @Test
    void IMG08_aRemovedImageLeavesTheListAndThenTheBucket() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = remove(admin, colourway, "\"4\"", ids.getFirst());

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        assertThat(response.getHeaders().getETag()).isEqualTo("\"5\"");
        var images = json(admin.get()
                        .uri("/" + colourway.productId())
                        .retrieve()
                        .toEntity(String.class))
                .at("/variants/0/images");
        assertThat(images.findValuesAsString("id")).containsExactly(ids.get(1), ids.get(2));
        assertThat(images.findValuesAsString("role")).containsExactly("MAIN", "HOVER");
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(storedFiles(colourway)).isEqualTo(2));
    }

    @Test
    void IMG08_aColourwayOfAProductOnSaleKeepsItsThreeImagesAndFiles() {
        var colourway = newColourway();
        var ids = threeImages(colourway);
        // Straight to ACTIVE: publishing (CAT-19) would also need a size, which this test is not about.
        jdbc.sql("UPDATE catalog.products SET status = 'ACTIVE', first_published_at = ? WHERE id = ?")
                .params(OffsetDateTime.parse("2026-12-01T00:00Z"), UUID.fromString(colourway.productId()))
                .update();

        var response = remove(admin, colourway, "\"4\"", ids.getFirst());

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(json(response).at("/code").asString()).isEqualTo("NOT_ENOUGH_IMAGES");
        assertThat(storedFiles(colourway)).isEqualTo(3);
    }

    @Test
    void IMG08_anImageThatIsNotInTheColourwayIs404() {
        var colourway = newColourway();
        threeImages(colourway);

        var response = remove(admin, colourway, "\"4\"", UUID.randomUUID().toString());

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(json(response).at("/code").asString()).isEqualTo("IMAGE_NOT_FOUND");
    }

    @Test
    void IMG10_aRemovalAgainstAnOutdatedETagIs412AndKeepsTheFile() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = remove(admin, colourway, "\"3\"", ids.getFirst());

        assertThat(response.getStatusCode().value()).isEqualTo(412);
        assertThat(storedFiles(colourway)).isEqualTo(3);
    }

    @Test
    void BR54_staffCannotRemoveImages() {
        var colourway = newColourway();
        var ids = threeImages(colourway);

        var response = remove(staff, colourway, "\"4\"", ids.getFirst());

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(storedFiles(colourway)).isEqualTo(3);
    }

    /** Uploads three images (versions 2 to 4) and returns their IDs in display order. */
    private List<String> threeImages(Colourway colourway) {
        ResponseEntity<String> last = null;
        for (int version = 1; version <= 3; version++) {
            last = upload(admin, colourway, "\"" + version + "\"", TestImages.png(), "shoe.png", null);
        }
        return json(last).at("/variants/0/images").findValuesAsString("id");
    }

    private static ResponseEntity<String> remove(
            RestClient client, Colourway colourway, String ifMatch, String imageId) {
        return client.delete()
                .uri("/" + colourway.productId() + "/variants/" + colourway.code() + "/images/" + imageId)
                .header(HttpHeaders.IF_MATCH, ifMatch)
                .retrieve()
                .toEntity(String.class);
    }

    private static ResponseEntity<String> reorder(
            RestClient client, Colourway colourway, String ifMatch, List<String> imageIds) {
        return client.put()
                .uri("/" + colourway.productId() + "/variants/" + colourway.code() + "/images/order")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, ifMatch)
                .body(Map.of("imageIds", imageIds))
                .retrieve()
                .toEntity(String.class);
    }

    /** A product with one white colourway, at version 1. */
    private Colourway newColourway() {
        var created = admin.post()
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"slug": "img-%s", "name": "Giày chạy bộ Nhịp Run", "description": "", "material": "Lưới",
                         "care": "Giặt tay", "category": "giay/chay-bo", "gender": "UNISEX"}
                        """.formatted(UUID.randomUUID()))
                .retrieve()
                .toEntity(String.class);
        var id = json(created).at("/id").asString();
        var code = "IM" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT) + "-WHT";
        admin.post()
                .uri("/" + id + "/variants")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .body("""
                        {"code": "%s", "colorName": "Trắng", "colorFamily": "WHITE", "price": {"listPrice": 2900000}}
                        """.formatted(code))
                .retrieve()
                .toEntity(String.class);
        return new Colourway(id, code);
    }

    private static ResponseEntity<String> upload(
            RestClient client, Colourway colourway, String ifMatch, byte[] bytes, String name, @Nullable String alt) {
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return name;
            }
        });
        if (alt != null) {
            parts.add("alt", alt);
        }
        return client.post()
                .uri("/" + colourway.productId() + "/variants/" + colourway.code() + "/images")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .header(HttpHeaders.IF_MATCH, ifMatch)
                .body(parts)
                .retrieve()
                .toEntity(String.class);
    }

    private long storedFiles(Colourway colourway) {
        return s3.listObjectsV2(request -> request.bucket(TestcontainersConfiguration.IMAGE_BUCKET)
                        .prefix("products/" + colourway.productId() + "/"))
                .keyCount();
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }

    private record Colourway(String productId, String code) {}
}
