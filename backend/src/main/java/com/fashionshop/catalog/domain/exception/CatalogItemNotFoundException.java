package com.fashionshop.catalog.domain.exception;

import com.fashionshop.catalog.domain.valueobject.ImageId;
import com.fashionshop.catalog.domain.valueobject.ProductId;
import com.fashionshop.catalog.domain.valueobject.VariantCode;
import com.fashionshop.shared.domain.DomainException;
import java.util.Map;

/** The product, colourway, size, image or category named in the URL does not exist. */
public class CatalogItemNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    private CatalogItemNotFoundException(CatalogErrorCode error, String message, String id) {
        super(error, message, Map.of("id", id));
    }

    public static CatalogItemNotFoundException product(ProductId id) {
        return new CatalogItemNotFoundException(
                CatalogErrorCode.PRODUCT_NOT_FOUND,
                "Không tìm thấy sản phẩm.",
                id.value().toString());
    }

    public static CatalogItemNotFoundException variant(VariantCode code) {
        return variant(code.value());
    }

    public static CatalogItemNotFoundException variant(String code) {
        return new CatalogItemNotFoundException(
                CatalogErrorCode.VARIANT_NOT_FOUND, "Sản phẩm không có phối màu " + code + ".", code);
    }

    public static CatalogItemNotFoundException image(ImageId id) {
        return new CatalogItemNotFoundException(
                CatalogErrorCode.IMAGE_NOT_FOUND,
                "Phối màu không có ảnh này.",
                id.value().toString());
    }

    /** NAV-04: a real 404, so a mistyped menu address is not indexed as an empty page. */
    public static CatalogItemNotFoundException category(String path) {
        return new CatalogItemNotFoundException(
                CatalogErrorCode.CATEGORY_PATH_NOT_FOUND, "Không có danh mục " + path + ".", path);
    }

    public static CatalogItemNotFoundException sku(String skuCode) {
        return new CatalogItemNotFoundException(
                CatalogErrorCode.SKU_NOT_FOUND, "Phối màu không có size " + skuCode + ".", skuCode);
    }
}
