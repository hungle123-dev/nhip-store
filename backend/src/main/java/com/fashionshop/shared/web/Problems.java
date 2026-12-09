package com.fashionshop.shared.web;

import java.net.URI;
import java.util.Locale;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

/**
 * The shape every error of the API shares (coding-conventions 3.4): a {@code type} URI built from the stable
 * {@code code}, the code itself, and the trace ID when there is one. The MVC exception handler and the security
 * filter chain both answer errors, so both go through here and cannot drift apart.
 */
public final class Problems {

    public static final String FORBIDDEN = "FORBIDDEN";
    public static final String FORBIDDEN_DETAIL = "Bạn không có quyền thực hiện thao tác này.";

    private static final String BASE_URI = "https://nhip.example/problems/";

    private Problems() {}

    /** Adds the type, the code and the trace ID to a problem built elsewhere. */
    public static void decorate(ProblemDetail problem, String code) {
        problem.setType(URI.create(BASE_URI + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setProperty("code", code);
        var traceId = MDC.get("traceId");
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
    }
}
