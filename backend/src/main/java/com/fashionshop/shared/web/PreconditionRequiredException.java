package com.fashionshop.shared.web;

/** A modifying request arrived without {@code If-Match}; answered with 428 Precondition Required. */
public class PreconditionRequiredException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PreconditionRequiredException() {
        super("Thiếu header If-Match. Hãy gửi kèm ETag nhận được khi đọc dữ liệu.");
    }
}
