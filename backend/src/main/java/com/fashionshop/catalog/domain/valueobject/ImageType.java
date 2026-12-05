package com.fashionshop.catalog.domain.valueobject;

import com.fashionshop.catalog.domain.exception.CatalogErrorCode;
import com.fashionshop.catalog.domain.exception.CatalogRuleViolationException;
import java.util.Arrays;
import java.util.Map;

/**
 * The image formats the shop accepts (BR-63, IMG-03), recognised by the first bytes of the file. The file
 * name and the {@code Content-Type} header are chosen by the client, so neither is trusted (lesson G8.05
 * 2.2, G8.01 6.5): an HTML page labelled {@code image/png} would otherwise be stored and served back.
 */
public enum ImageType {
    JPEG("jpg", "image/jpeg"),
    PNG("png", "image/png"),
    WEBP("webp", "image/webp");

    /** How many leading bytes {@link #detect} needs. */
    public static final int HEADER_LENGTH = 12;

    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] RIFF = {'R', 'I', 'F', 'F'};
    private static final byte[] WEBP_MARK = {'W', 'E', 'B', 'P'};

    private final String extension;
    private final String mediaType;

    ImageType(String extension, String mediaType) {
        this.extension = extension;
        this.mediaType = mediaType;
    }

    /**
     * An allowlist: anything that is not one of the three known signatures is refused, whatever it is
     * (lesson G8.05 2.2).
     *
     * @param header the first {@link #HEADER_LENGTH} bytes of the file, or all of it if shorter
     */
    public static ImageType detect(byte[] header) {
        if (startsWith(header, 0, JPEG_MAGIC)) {
            return JPEG;
        }
        if (startsWith(header, 0, PNG_MAGIC)) {
            return PNG;
        }
        // RIFF, 4 bytes of length, then WEBP
        if (startsWith(header, 0, RIFF) && startsWith(header, 8, WEBP_MARK)) {
            return WEBP;
        }
        throw new CatalogRuleViolationException(
                CatalogErrorCode.UNSUPPORTED_IMAGE,
                "Chỉ nhận ảnh JPEG, PNG hoặc WebP.",
                Map.of(
                        "accepted",
                        Arrays.stream(values()).map(ImageType::mediaType).toList()));
    }

    public String extension() {
        return extension;
    }

    public String mediaType() {
        return mediaType;
    }

    private static boolean startsWith(byte[] data, int offset, byte[] prefix) {
        return data.length >= offset + prefix.length
                && Arrays.equals(data, offset, offset + prefix.length, prefix, 0, prefix.length);
    }
}
