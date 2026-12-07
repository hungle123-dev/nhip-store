package com.fashionshop.inventory.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fashionshop.IntegrationTest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** INV-01 → INV-10 over real HTTP and PostgreSQL: the row lock is the database's behaviour, not ours. */
@IntegrationTest
class StockApiIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient admin;
    private final RestClient staff;

    @Autowired
    JdbcClient jdbc;

    StockApiIT(@Value("${local.server.port}") int port) {
        var base = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/v1/admin")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        this.admin = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.ADMIN_USER, IntegrationTest.ADMIN_PASSWORD))
                .build();
        this.staff = base.clone()
                .defaultHeaders(h -> h.setBasicAuth(IntegrationTest.STAFF_USER, IntegrationTest.STAFF_PASSWORD))
                .build();
    }

    @Test
    void INV01_INV02_staffReceivesThenAdjustsAndEachAnswerCarriesTheNewStock() {
        var sku = newSku();

        var received = move(staff, sku, 10, "RECEIPT", null);
        var damaged = move(staff, sku, -3, "DAMAGED", "Rách hộp");

        assertThat(received.getStatusCode().value()).isEqualTo(201);
        assertThat(json(received).at("/onHand").asInt()).isEqualTo(10);
        assertThat(json(damaged).at("/onHand").asInt()).isEqualTo(7);
        assertThat(json(damaged).at("/available").asInt()).isEqualTo(7);
        assertThat(json(damaged).at("/actor").asString()).isEqualTo(IntegrationTest.STAFF_USER);
    }

    @Test
    void INV05_eachChangeLeavesOneLedgerLineWithEveryField() {
        var sku = newSku();
        move(admin, sku, 4, "RECEIPT", null);

        var response = move(admin, sku, -1, "OTHER", "Mẫu trưng bày");

        var line = jdbc.sql("SELECT change, on_hand_after, reason, note, actor, occurred_at IS NOT NULL AS timed"
                        + " FROM inventory.stock_movements WHERE id = ?")
                .param(UUID.fromString(json(response).at("/id").asString()))
                .query()
                .singleRow();
        assertThat(line)
                .containsEntry("change", -1)
                .containsEntry("on_hand_after", 3)
                .containsEntry("reason", "OTHER")
                .containsEntry("note", "Mẫu trưng bày")
                .containsEntry("actor", IntegrationTest.ADMIN_USER)
                .containsEntry("timed", true);
        assertThat(ledgerLines(sku)).isEqualTo(2);
    }

    /** INV-05: append-only even for SQL written by hand, not only for the application. */
    @Test
    void INV05_theLedgerCannotBeChangedOrDeleted() {
        var sku = newSku();
        var id = UUID.fromString(
                json(move(admin, sku, 4, "RECEIPT", null)).at("/id").asString());

        assertThatThrownBy(() -> jdbc.sql("UPDATE inventory.stock_movements SET change = 40 WHERE id = ?")
                        .param(id)
                        .update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM inventory.stock_movements WHERE id = ?")
                        .param(id)
                        .update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
    }

    @Test
    void INV04_goingBelowZeroIs422AndChangesNothing() {
        var sku = newSku();
        move(admin, sku, 2, "RECEIPT", null);

        var response = move(admin, sku, -3, "STOCKTAKE", null);

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(json(response).at("/code").asString()).isEqualTo("STOCK_BELOW_RESERVED");
        assertThat(onHand(sku)).isEqualTo(2);
        assertThat(ledgerLines(sku)).isEqualTo(1);
    }

    @Test
    void INV04_goingBelowWhatIsReservedIs422() {
        var sku = newSku();
        move(admin, sku, 10, "RECEIPT", null);
        // Reservations arrive with checkout (M3); set one by hand.
        jdbc.sql("UPDATE inventory.stock_items SET reserved = 6 WHERE sku_id = (SELECT id FROM catalog.skus"
                        + " WHERE code = ?)")
                .param(sku)
                .update();

        var tooMuch = move(admin, sku, -5, "DAMAGED", null);
        var justEnough = move(admin, sku, -4, "DAMAGED", null);

        assertThat(tooMuch.getStatusCode().value()).isEqualTo(422);
        assertThat(justEnough.getStatusCode().value()).isEqualTo(201);
        assertThat(json(justEnough).at("/available").asInt()).isZero();
    }

    /** A first change that would go negative must not leave an empty stock row behind either. */
    @Test
    void INV04_aFirstChangeThatGoesNegativeLeavesNoRow() {
        var sku = newSku();

        assertThat(move(admin, sku, -1, "STOCKTAKE", null).getStatusCode().value())
                .isEqualTo(422);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM inventory.stock_items i JOIN catalog.skus s ON s.id = i.sku_id"
                                + " WHERE s.code = ?")
                        .param(sku)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void INV03_otherWithoutANoteIs422() {
        var response = move(admin, newSku(), -1, "OTHER", null);

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(json(response).at("/code").asString()).isEqualTo("NOTE_REQUIRED");
    }

    @Test
    void INV08_aSizeTheCatalogDoesNotKnowIs404() {
        var response = move(admin, "NOPE-" + UUID.randomUUID().toString().substring(0, 6), 1, "RECEIPT", null);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(json(response).at("/code").asString()).isEqualTo("SKU_NOT_FOUND");
    }

    /**
     * INV-06: 50 changes to one size at the same moment, half adding 2 and half taking 1. Read-then-write would
     * lose some; the conditional UPDATE waits on the row lock and keeps them all (lessons G0.15 4, G5.03 7).
     */
    @Test
    void INV06_fiftyChangesAtOnceAreAllKept() throws Exception {
        var sku = newSku();
        move(admin, sku, 100, "RECEIPT", null);
        var start = new CountDownLatch(1);
        var results = new ArrayList<Future<Integer>>();
        try (var pool = Executors.newFixedThreadPool(50)) {
            for (int i = 0; i < 50; i++) {
                var adds = i % 2 == 0;
                results.add(pool.submit(() -> {
                    start.await();
                    return move(staff, sku, adds ? 2 : -1, adds ? "RECEIPT" : "DAMAGED", null)
                            .getStatusCode()
                            .value();
                }));
            }
            start.countDown();
            for (var result : results) {
                assertThat(result.get()).isEqualTo(201);
            }
        }

        assertThat(onHand(sku)).isEqualTo(100 + 25 * 2 - 25);
        assertThat(ledgerLines(sku)).isEqualTo(51);
    }

    @Test
    void INV07_withoutAKeyIs400AndChangesNothing() {
        var sku = newSku();

        var response = move(staff, sku, 5, "RECEIPT", null, null);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(json(response).at("/code").asString()).isEqualTo("IDEMPOTENCY_KEY_REQUIRED");
        assertThat(ledgerLines(sku)).isZero();
    }

    /** The lost-answer case of lesson G4.01 4.2: the retry gets the first answer, the stock moves once. */
    @Test
    void INV07_theSameKeyTwiceAddsOnceAndAnswersTheSame() {
        var sku = newSku();
        var key = UUID.randomUUID().toString();

        var first = move(staff, sku, 10, "RECEIPT", null, key);
        var retry = move(staff, sku, 10, "RECEIPT", null, key);

        assertThat(retry.getStatusCode().value()).isEqualTo(201);
        assertThat(json(retry)).isEqualTo(json(first));
        assertThat(onHand(sku)).isEqualTo(10);
        assertThat(ledgerLines(sku)).isEqualTo(1);
    }

    @Test
    void INV07_theSameKeyWithAnotherChangeIs422() {
        var sku = newSku();
        var key = UUID.randomUUID().toString();
        move(staff, sku, 10, "RECEIPT", null, key);

        var reused = move(staff, sku, 50, "RECEIPT", null, key);

        assertThat(reused.getStatusCode().value()).isEqualTo(422);
        assertThat(json(reused).at("/code").asString()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
        assertThat(onHand(sku)).isEqualTo(10);
    }

    /** Keys belong to a user: another one who happens to send the same key must not get this answer. */
    @Test
    void INV07_theSameKeyFromAnotherUserIsAnotherRequest() {
        var sku = newSku();
        var key = UUID.randomUUID().toString();

        var byStaff = move(staff, sku, 10, "RECEIPT", null, key);
        var byAdmin = move(admin, sku, 10, "RECEIPT", null, key);

        assertThat(byAdmin.getStatusCode().value()).isEqualTo(201);
        assertThat(json(byAdmin).at("/actor").asString()).isEqualTo(IntegrationTest.ADMIN_USER);
        assertThat(json(byAdmin).at("/id")).isNotEqualTo(json(byStaff).at("/id"));
        assertThat(onHand(sku)).isEqualTo(20);
    }

    /** The key is kept only with the change it guards (ADR-0014): a refused change can be tried again. */
    @Test
    void INV07_aRefusedChangeDoesNotUseUpItsKey() {
        var sku = newSku();
        var key = UUID.randomUUID().toString();

        var refused = move(staff, sku, -3, "STOCKTAKE", null, key);
        move(staff, sku, 5, "RECEIPT", null);
        var retried = move(staff, sku, -3, "STOCKTAKE", null, key);

        assertThat(refused.getStatusCode().value()).isEqualTo(422);
        assertThat(retried.getStatusCode().value()).isEqualTo(201);
        assertThat(onHand(sku)).isEqualTo(2);
    }

    /**
     * Ten retries of one change at once (lesson G4.12 6.3): the first claims the key, the others wait on it
     * and then answer with its result. Without the claim this would receive the goods ten times.
     */
    @Test
    void INV07_tenRetriesAtOnceAddOnce() throws Exception {
        var sku = newSku();
        var key = UUID.randomUUID().toString();
        var start = new CountDownLatch(1);
        var results = new ArrayList<Future<ResponseEntity<String>>>();
        try (var pool = Executors.newFixedThreadPool(10)) {
            for (int i = 0; i < 10; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return move(staff, sku, 7, "RECEIPT", null, key);
                }));
            }
            start.countDown();
            var ids = new HashSet<String>();
            for (var result : results) {
                var response = result.get();
                assertThat(response.getStatusCode().value()).isEqualTo(201);
                ids.add(json(response).at("/id").asString());
            }
            assertThat(ids).hasSize(1);
        }

        assertThat(onHand(sku)).isEqualTo(7);
        assertThat(ledgerLines(sku)).isEqualTo(1);
    }

    @Test
    void INV09_aSizeNeverReceivedShowsZeroAndAnUnknownCodeIs404() {
        var sku = newSku();

        var level = staff.get().uri("/stock/" + sku).retrieve().toEntity(String.class);
        var unknown = staff.get().uri("/stock/NOPE-42").retrieve().toEntity(String.class);

        assertThat(level.getStatusCode().value()).isEqualTo(200);
        assertThat(json(level).at("/onHand").asInt()).isZero();
        assertThat(json(level).at("/available").asInt()).isZero();
        assertThat(unknown.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void INV09_theLevelReadsWhatTheChangesLeft() {
        var sku = newSku();
        move(staff, sku, 10, "RECEIPT", null);
        move(staff, sku, -3, "DAMAGED", null);

        var level = json(staff.get().uri("/stock/" + sku).retrieve().toEntity(String.class));

        assertThat(level.at("/onHand").asInt()).isEqualTo(7);
        assertThat(level.at("/available").asInt()).isEqualTo(7);
    }

    /**
     * Lesson G4.01 8.2: with an offset, a line received while someone is on page 1 pushes a line they have
     * seen onto page 2. With the cursor, page 2 starts after the last line shown, whatever arrived since.
     */
    @Test
    void INV09_pagesGoNewestFirstAndNeverRepeatALineWhileNewOnesArrive() {
        var sku = newSku();
        for (int i = 0; i < 5; i++) {
            move(staff, sku, 1, "RECEIPT", null);
        }

        var first = movements(sku, null);
        move(staff, sku, 1, "RECEIPT", null);
        var second = movements(sku, first.at("/nextCursor").asString());
        var third = movements(sku, second.at("/nextCursor").asString());

        assertThat(onHandAfter(first)).containsExactly(5, 4);
        assertThat(onHandAfter(second)).containsExactly(3, 2);
        assertThat(onHandAfter(third)).containsExactly(1);
        assertThat(third.has("nextCursor")).isFalse();
    }

    /**
     * BR-25 ⚙5 at both sides of the line, with reserved stock counted, and Q-S7: a size never received is not
     * listed. The list is shared with every other test, so only this test's sizes are looked at.
     */
    @Test
    void INV10_listsSizesAtOrBelowTheThresholdFewestFirst() {
        var five = newSku();
        var six = newSku();
        var reservedDown = newSku();
        var one = newSku();
        var neverReceived = newSku();
        move(staff, five, 5, "RECEIPT", null);
        move(staff, six, 6, "RECEIPT", null);
        move(staff, reservedDown, 8, "RECEIPT", null);
        reserve(reservedDown, 4);
        move(staff, one, 1, "RECEIPT", null);

        var listed = lowStock().stream()
                .filter(row -> List.of(five, six, reservedDown, one, neverReceived)
                        .contains(row.at("/skuCode").asString()))
                .toList();

        assertThat(listed).extracting(row -> row.at("/skuCode").asString()).containsExactly(one, reservedDown, five);
        assertThat(listed.get(1).at("/available").asInt()).isEqualTo(4);
        assertThat(listed.get(1).at("/productName").asString()).isEqualTo("Giày chạy bộ Nhịp Run");
        assertThat(listed.get(1).at("/size").asString()).isEqualTo("42");
    }

    /** Every page of the low-stock list. */
    private List<JsonNode> lowStock() {
        var rows = new ArrayList<JsonNode>();
        for (int page = 1; ; page++) {
            var body = json(staff.get()
                    .uri("/stock/low?size=48&page=" + page)
                    .retrieve()
                    .toEntity(String.class));
            body.at("/items").forEach(rows::add);
            if (page >= body.at("/page/totalPages").asInt()) {
                return rows;
            }
        }
    }

    /** Reservations start in M3 (US-16); until then a test sets them by hand. */
    private void reserve(String sku, int reserved) {
        jdbc.sql("UPDATE inventory.stock_items SET reserved = ? WHERE sku_id = (SELECT id FROM catalog.skus"
                        + " WHERE code = ?)")
                .params(reserved, sku)
                .update();
    }

    private static ResponseEntity<String> move(RestClient client, String sku, int change, String reason, String note) {
        return move(client, sku, change, reason, note, UUID.randomUUID().toString());
    }

    /** {@code key} null sends no {@code Idempotency-Key} at all. */
    private static ResponseEntity<String> move(
            RestClient client, String sku, int change, String reason, String note, String key) {
        var body = note == null ? """
                  {"change": %d, "reason": "%s"}
                  """.formatted(change, reason) : """
                  {"change": %d, "reason": "%s", "note": "%s"}
                  """.formatted(change, reason, note);
        return client.post()
                .uri("/stock/" + sku + "/movements")
                .headers(h -> {
                    if (key != null) {
                        h.set("Idempotency-Key", key);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(String.class);
    }

    /** A product with one colourway and size 42, made through the catalog API; returns the SKU code. */
    private String newSku() {
        var product = json(admin.post()
                        .uri("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"slug": "stk-%s", "name": "Giày chạy bộ Nhịp Run", "description": "", "material": "Lưới",
                                 "care": "Giặt tay", "category": "giay/chay-bo", "gender": "UNISEX"}
                                """.formatted(UUID.randomUUID()))
                        .retrieve()
                        .toEntity(String.class))
                .at("/id")
                .asString();
        var code = "ST" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT) + "-WHT";
        admin.post()
                .uri("/products/" + product + "/variants")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .body("""
                        {"code": "%s", "colorName": "Trắng", "colorFamily": "WHITE", "price": {"listPrice": 2900000}}
                        """.formatted(code))
                .retrieve()
                .toEntity(String.class);
        admin.post()
                .uri("/products/" + product + "/variants/" + code + "/skus")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.IF_MATCH, "\"1\"")
                .body("""
                        {"size": "42", "sizeOrder": 42}
                        """)
                .retrieve()
                .toEntity(String.class);
        return code + "-42";
    }

    private JsonNode movements(String sku, String cursor) {
        var uri = "/stock/" + sku + "/movements?limit=2" + (cursor == null ? "" : "&cursor=" + cursor);
        return json(staff.get().uri(uri).retrieve().toEntity(String.class));
    }

    private static List<Integer> onHandAfter(JsonNode page) {
        var values = new ArrayList<Integer>();
        page.at("/items").forEach(line -> values.add(line.at("/onHandAfter").asInt()));
        return values;
    }

    private int onHand(String sku) {
        return jdbc.sql("SELECT i.on_hand FROM inventory.stock_items i JOIN catalog.skus s ON s.id = i.sku_id"
                        + " WHERE s.code = ?")
                .param(sku)
                .query(Integer.class)
                .single();
    }

    private long ledgerLines(String sku) {
        return jdbc.sql("SELECT COUNT(*) FROM inventory.stock_movements m JOIN catalog.skus s ON s.id = m.sku_id"
                        + " WHERE s.code = ?")
                .param(sku)
                .query(Long.class)
                .single();
    }

    private static JsonNode json(ResponseEntity<String> response) {
        return JSON.readTree(response.getBody());
    }
}
