package com.fashionshop.shared.domain;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.UUID;

/**
 * Generates RFC 9562 version 7 UUIDs: 48 bits of Unix time in milliseconds, then random bits.
 * IDs are created by the application (an aggregate has its ID before it is saved) and sort by
 * creation time, which keeps B-tree indexes compact (docs/engineering/coding-conventions.md 2.3).
 */
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long VERSION_7 = 0x7000L;
    private static final long VARIANT_RFC = 0x8000_0000_0000_0000L;

    private UuidV7() {}

    public static UUID generate(Clock clock) {
        long millis = clock.millis();
        long randA = RANDOM.nextLong() & 0x0FFFL;
        long randB = RANDOM.nextLong() & 0x3FFF_FFFF_FFFF_FFFFL;
        long mostSigBits = (millis << 16) | VERSION_7 | randA;
        long leastSigBits = VARIANT_RFC | randB;
        return new UUID(mostSigBits, leastSigBits);
    }
}
