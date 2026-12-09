package com.fashionshop.catalog.domain.exception;

import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.Slug;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.DomainException;
import java.util.Map;

/**
 * Every business error of the catalog. The {@link CatalogErrorCode} says what went wrong and, through its
 * category, which HTTP status the client gets; clients and tests branch on that code, never on the message.
 * Errors raised from several places have a factory here; an error raised in one place only is built there.
 */
public class CatalogException extends DomainException {

    private static final long serialVersionUID = 1L;

    public CatalogException(CatalogErrorCode error, String message, Map<String, Object> arguments) {
        super(error, message, arguments);
    }

    public static CatalogException productNotFound(ProductId id) {
        return notFound(
                CatalogErrorCode.PRODUCT_NOT_FOUND,
                "Không tìm thấy sản phẩm.",
                id.value().toString());
    }

    public static CatalogException variantNotFound(VariantCode code) {
        return variantNotFound(code.value());
    }

    public static CatalogException variantNotFound(String code) {
        return notFound(CatalogErrorCode.VARIANT_NOT_FOUND, "Sản phẩm không có phối màu " + code + ".", code);
    }

    public static CatalogException skuNotFound(String skuCode) {
        return notFound(CatalogErrorCode.SKU_NOT_FOUND, "Phối màu không có size " + skuCode + ".", skuCode);
    }

    public static CatalogException imageNotFound(ImageId id) {
        return notFound(
                CatalogErrorCode.IMAGE_NOT_FOUND,
                "Phối màu không có ảnh này.",
                id.value().toString());
    }

    /** NAV-04: a real 404, so a mistyped menu address is not indexed as an empty page. */
    public static CatalogException categoryPathNotFound(String path) {
        return notFound(CatalogErrorCode.CATEGORY_PATH_NOT_FOUND, "Không có danh mục " + path + ".", path);
    }

    /** The URL name is used by another product. */
    public static CatalogException slugTaken(Slug slug) {
        return taken(CatalogErrorCode.SLUG_TAKEN, "Đường dẫn " + slug + " đã được dùng.", slug.value());
    }

    /** The colourway code is used anywhere in the catalog (it is part of the product URL). */
    public static CatalogException variantCodeTaken(VariantCode code) {
        return taken(CatalogErrorCode.VARIANT_CODE_TAKEN, "Mã phối màu " + code + " đã được dùng.", code.value());
    }

    /** The barcode belongs to another size, in this product or another. */
    public static CatalogException gtinTaken(String gtin) {
        return taken(CatalogErrorCode.GTIN_TAKEN, "Mã vạch " + gtin + " đã được dùng.", gtin);
    }

    /**
     * A slug, code, GTIN, colour or size that must be unique is already used. Raised by the domain for clashes
     * inside one product, by use cases for clashes with other products, and by the repository when a database
     * unique constraint catches two requests racing past those checks.
     */
    public static CatalogException taken(CatalogErrorCode error, String message, String value) {
        return new CatalogException(error, message, Map.of("value", value));
    }

    /** As {@link #taken(CatalogErrorCode, String, String)}, when the database does not say which value. */
    public static CatalogException taken(CatalogErrorCode error, String message) {
        return new CatalogException(error, message, Map.of());
    }

    private static CatalogException notFound(CatalogErrorCode error, String message, String id) {
        return new CatalogException(error, message, Map.of("id", id));
    }
}
