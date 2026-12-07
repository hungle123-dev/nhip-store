package com.fashionshop.shared.web;

/** A query parameter or header the server cannot read; answered with 400 {@code VALIDATION_FAILED}. */
public class InvalidParameterException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String parameter;

    public InvalidParameterException(String parameter, String message) {
        super(message);
        this.parameter = parameter;
    }

    /** A cursor that this server did not hand out, or that was cut or changed on the way. */
    public static InvalidParameterException cursor() {
        return new InvalidParameterException(
                Cursors.PARAMETER, "không đọc được; hãy gửi lại đúng nextCursor đã nhận, hoặc bỏ đi để xem từ đầu");
    }

    public String parameter() {
        return parameter;
    }
}
