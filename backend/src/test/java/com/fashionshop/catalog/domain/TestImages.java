package com.fashionshop.catalog.domain;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Bytes that start like real image files. Only the signature matters to the shop (IMG-03): it stores the
 * original and never decodes it, so the rest is padding.
 */
public final class TestImages {

    private TestImages() {}

    public static byte[] jpeg() {
        return padded(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
    }

    public static byte[] png() {
        return padded(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
    }

    public static byte[] webp() {
        return padded(new byte[] {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P'});
    }

    /** What an attacker would upload with the label {@code image/png} (lesson G8.01 6.5). */
    public static byte[] html() {
        return "<html><script>alert(document.cookie)</script></html>".getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] padded(byte[] signature) {
        return Arrays.copyOf(signature, 64);
    }
}
