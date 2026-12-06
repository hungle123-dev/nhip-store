package com.fashionshop.shared.persistence;

import com.fashionshop.shared.application.IdempotencyStore;
import com.fashionshop.shared.application.IdempotentRequest;
import com.fashionshop.shared.domain.IdempotencyKeyReusedException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code platform.idempotency_keys} in plain SQL: claiming needs {@code INSERT ... ON CONFLICT DO NOTHING},
 * one atomic statement, where a JPA save would check and then insert (lesson G4.12 6.3).
 */
@Component
class JdbcIdempotencyStore implements IdempotencyStore {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock clock;

    JdbcIdempotencyStore(JdbcClient jdbc, JsonMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public <T> Optional<T> claim(IdempotentRequest request, Class<T> resultType) {
        // While another transaction holds this key (it has inserted but not committed), the insert waits for it.
        // Then: it committed, so nothing is inserted and its row is read below; or it rolled back, so we insert.
        var inserted = jdbc.sql("INSERT INTO platform.idempotency_keys"
                        + " (scope, idempotency_key, request_hash, created_at) VALUES (?, ?, ?, ?)"
                        + " ON CONFLICT (scope, idempotency_key) DO NOTHING")
                .params(
                        request.scope(),
                        request.key(),
                        request.fingerprint(),
                        OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC))
                .update();
        if (inserted == 1) {
            return Optional.empty();
        }
        var earlier = jdbc.sql("SELECT request_hash, response::text AS response FROM platform.idempotency_keys"
                        + " WHERE scope = ? AND idempotency_key = ?")
                .params(request.scope(), request.key())
                .query((rs, row) -> new Earlier(rs.getString("request_hash"), rs.getString("response")))
                .single();
        if (!earlier.requestHash().equals(request.fingerprint())) {
            throw new IdempotencyKeyReusedException();
        }
        if (earlier.response() == null) {
            // Only the claiming transaction can see its row without a response, and it never claims twice.
            throw new IllegalStateException("Idempotency key claimed twice in one transaction");
        }
        return Optional.of(json.readValue(earlier.response(), resultType));
    }

    @Override
    public void complete(IdempotentRequest request, Object result) {
        jdbc.sql("UPDATE platform.idempotency_keys SET response = CAST(? AS jsonb)"
                        + " WHERE scope = ? AND idempotency_key = ?")
                .params(json.writeValueAsString(result), request.scope(), request.key())
                .update();
    }

    private record Earlier(String requestHash, @Nullable String response) {}
}
