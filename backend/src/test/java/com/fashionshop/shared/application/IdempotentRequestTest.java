package com.fashionshop.shared.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** INV-07: the fingerprint tells two requests apart whenever their input differs, and only then. */
class IdempotentRequestTest {

    private static final UUID KEY = UUID.fromString("0190a3c4-7b2e-7c1d-9e8f-123456789abc");

    @Test
    void INV07_theSameInputGivesTheSameFingerprint() {
        var first = IdempotentRequest.of("staff", KEY, "op", "RN1024-WHT-42", 5, null);
        var retry = IdempotentRequest.of("staff", KEY, "op", "RN1024-WHT-42", 5, null);

        assertThat(retry).isEqualTo(first);
        assertThat(first.fingerprint()).hasSize(64);
    }

    @Test
    void INV07_fieldsCannotRunIntoEachOther() {
        var ab = IdempotentRequest.of("staff", KEY, "op", "ab", "c");
        var abc = IdempotentRequest.of("staff", KEY, "op", "a", "bc");

        assertThat(ab.fingerprint()).isNotEqualTo(abc.fingerprint());
    }

    /** A missing note and a note that says "null" are different requests. */
    @Test
    void INV07_aMissingValueIsNotTheWordNull() {
        var missing = IdempotentRequest.of("staff", KEY, "op", (Object) null);
        var word = IdempotentRequest.of("staff", KEY, "op", "null");

        assertThat(missing.fingerprint()).isNotEqualTo(word.fingerprint());
    }

    @Test
    void INV07_theOperationIsPartOfTheFingerprint() {
        var receive = IdempotentRequest.of("staff", KEY, "inventory.record-stock-movement", 5);
        var other = IdempotentRequest.of("staff", KEY, "ordering.place-order", 5);

        assertThat(receive.fingerprint()).isNotEqualTo(other.fingerprint());
    }
}
