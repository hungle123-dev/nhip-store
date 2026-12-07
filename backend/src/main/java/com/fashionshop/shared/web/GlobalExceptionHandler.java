package com.fashionshop.shared.web;

import com.fashionshop.shared.domain.DomainException;
import com.fashionshop.shared.domain.ErrorCategory;
import com.fashionshop.shared.domain.SharedError;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * The single place that turns exceptions into RFC 9457 Problem Details
 * (docs/engineering/coding-conventions.md 2.6 and 3.4). Controllers never catch exceptions to build errors.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String PROBLEM_BASE_URI = "https://nhip.example/problems/";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * The exception's {@code arguments} go out under one {@code arguments} member, so the client can show what
     * exactly is wrong (CAT-20 lists every gap) without parsing the message. One member rather than one per
     * argument: an argument called {@code status} must not clash with the standard field.
     */
    @ExceptionHandler(DomainException.class)
    ProblemDetail handleDomain(DomainException ex) {
        var errorCode = ex.errorCode();
        var problem = ProblemDetail.forStatusAndDetail(statusOf(errorCode.category()), ex.getMessage());
        decorate(problem, errorCode.code());
        if (!ex.arguments().isEmpty()) {
            problem.setProperty("arguments", ex.arguments());
        }
        log.warn("Business rule rejected request code={} message={}", errorCode.code(), ex.getMessage());
        return problem;
    }

    /** The only place that turns a business error category into HTTP (lesson G4.01 5.2, 5.3). */
    static HttpStatus statusOf(ErrorCategory category) {
        return switch (category) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RULE_VIOLATION -> HttpStatus.UNPROCESSABLE_CONTENT;
            case STALE_VERSION -> HttpStatus.PRECONDITION_FAILED;
            case UNSUPPORTED_CONTENT -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        };
    }

    @ExceptionHandler(PreconditionRequiredException.class)
    ProblemDetail handlePreconditionRequired(PreconditionRequiredException ex) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_REQUIRED, ex.getMessage());
        decorate(problem, "PRECONDITION_REQUIRED");
        return problem;
    }

    /**
     * INV-07. A missing key has its own code, so the client knows to add the header rather than fix a field; a
     * key that is not a UUID is an ordinary malformed input.
     */
    @ExceptionHandler(BadIdempotencyKeyException.class)
    ProblemDetail handleBadIdempotencyKey(BadIdempotencyKeyException ex) {
        if (ex.isMissing()) {
            var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
            decorate(problem, "IDEMPOTENCY_KEY_REQUIRED");
            return problem;
        }
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không hợp lệ.");
        decorate(problem, "VALIDATION_FAILED");
        problem.setProperty(
                "errors", List.of(new FieldViolation(IdempotencyKeys.HEADER, String.valueOf(ex.getMessage()))));
        return problem;
    }

    /** A query parameter that passed binding but cannot be read, such as a cursor we did not hand out. */
    @ExceptionHandler(InvalidParameterException.class)
    ProblemDetail handleInvalidParameter(InvalidParameterException ex) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không hợp lệ.");
        decorate(problem, "VALIDATION_FAILED");
        problem.setProperty("errors", List.of(new FieldViolation(ex.parameter(), String.valueOf(ex.getMessage()))));
        return problem;
    }

    /** Two edits committed at the same moment: the database version check caught the loser. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleConcurrentEdit(OptimisticLockingFailureException ex) {
        log.warn("Concurrent edit rejected: {}", ex.getMessage());
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.PRECONDITION_FAILED, "Dữ liệu vừa được người khác thay đổi. Hãy tải lại rồi sửa tiếp.");
        decorate(problem, SharedError.STALE_VERSION.code());
        return problem;
    }

    /**
     * {@code @PreAuthorize} on a use case refused the caller. URL rules usually stop them earlier; this is the
     * second line (architecture.md 9). Without it the catch-all below would turn a refusal into a 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied by method security: {}", ex.getMessage());
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Bạn không có quyền làm việc này.");
        decorate(problem, "FORBIDDEN");
        return problem;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Đã có lỗi xảy ra.");
        decorate(problem, "INTERNAL_ERROR");
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, "Dữ liệu gửi lên không hợp lệ.");
        decorate(problem, "VALIDATION_FAILED");
        List<FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldViolation(e.getField(), String.valueOf(e.getDefaultMessage())))
                .toList();
        problem.setProperty("errors", errors);
        return ResponseEntity.status(status).headers(headers).body(problem);
    }

    /**
     * A constraint on a query parameter, path variable, header or multipart part ({@code @Size} on
     * {@code alt}). Same answer as a bad body (GEN-03): one {@code code} for "your input has the wrong shape",
     * whatever part of the request carried it.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, "Dữ liệu gửi lên không hợp lệ.");
        decorate(problem, "VALIDATION_FAILED");
        List<FieldViolation> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldViolation(
                                parameterName(result.getMethodParameter()), String.valueOf(error.getDefaultMessage()))))
                .toList();
        problem.setProperty("errors", errors);
        return ResponseEntity.status(status).headers(headers).body(problem);
    }

    /** The name the client used ({@code ?alt=}), which may differ from the Java parameter name. */
    private static String parameterName(MethodParameter parameter) {
        var param = parameter.getParameterAnnotation(RequestParam.class);
        if (param != null && !param.name().isEmpty()) {
            return param.name();
        }
        var part = parameter.getParameterAnnotation(RequestPart.class);
        if (part != null && !part.name().isEmpty()) {
            return part.name();
        }
        var header = parameter.getParameterAnnotation(RequestHeader.class);
        if (header != null && !header.name().isEmpty()) {
            return header.name();
        }
        var path = parameter.getParameterAnnotation(PathVariable.class);
        if (path != null && !path.name().isEmpty()) {
            return path.name();
        }
        return String.valueOf(parameter.getParameterName());
    }

    /**
     * Spring MVC's own errors (400 unreadable body, 404, 405, 415…) arrive here already as Problem Details.
     * Give them the same {@code type}/{@code code}/{@code traceId} shape as business errors, so the frontend
     * handles every error by {@code code} alone.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // Spring passes body == null and builds the ProblemDetail inside super, so decorate the result.
        var response = super.handleExceptionInternal(ex, body, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem && !hasCode(problem)) {
            decorate(problem, codeFor(status));
        }
        return response;
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey("code");
    }

    private static String codeFor(HttpStatusCode status) {
        var known = HttpStatus.resolve(status.value());
        return known == null ? "HTTP_" + status.value() : known.name();
    }

    private static void decorate(ProblemDetail problem, String code) {
        problem.setType(
                URI.create(PROBLEM_BASE_URI + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setProperty("code", code);
        var traceId = MDC.get("traceId");
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
    }

    record FieldViolation(String field, String message) {}
}
