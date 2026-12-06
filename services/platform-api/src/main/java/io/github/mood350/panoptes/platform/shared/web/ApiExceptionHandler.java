package io.github.mood350.panoptes.platform.shared.web;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Format d'erreur unique : Problem Details (RFC 9457) avec les extensions du contrat public
 * ({@code code}, {@code correlation_id}, {@code errors[]}). Aucun détail technique n'est renvoyé.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TYPE_BASE = "https://docs.panoptes.example/errors/";
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> Map.of("pointer", pointer(e), "code", String.valueOf(e.getCode()).toUpperCase(Locale.ROOT),
                        "message", String.valueOf(e.getDefaultMessage())))
                .toList();
        ProblemDetail body = problem(HttpStatus.UNPROCESSABLE_CONTENT, "VALIDATION_FAILED",
                "La requête ne respecte pas le contrat", errors.size() + " champ(s) invalide(s).", request);
        body.setProperty("errors", errors);
        return ResponseEntity.unprocessableContent().headers(headers).body(body);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().headers(headers).body(problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Requête illisible", "Le corps de la requête n'est pas un JSON valide.", request));
    }

    /** Erreurs du framework (404, 405, 415…) : même format, sans détail interne. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        HttpStatus s = HttpStatus.valueOf(status.value());
        return ResponseEntity.status(status).headers(headers)
                .body(problem(s, codeFor(s), s.getReasonPhrase(), null, request));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        LOG.error("Erreur interne inattendue", ex);
        return ResponseEntity.internalServerError().body(problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Erreur interne", "Réessayer ; communiquer correlation_id au support si l'erreur persiste.", request));
    }

    static String codeFor(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "NOT_FOUND";
            // Absent du contrat public v1 : ajout de METHOD_NOT_ALLOWED proposé, en attente de validation.
            case METHOD_NOT_ALLOWED -> "METHOD_NOT_ALLOWED";
            case UNSUPPORTED_MEDIA_TYPE -> "UNSUPPORTED_MEDIA_TYPE";
            case CONTENT_TOO_LARGE -> "PAYLOAD_TOO_LARGE";
            case SERVICE_UNAVAILABLE -> "SERVICE_UNAVAILABLE";
            // shortcut: autres 4xx du framework (406…) sans code dédié dans le contrat ; à compléter avec PAN-012
            default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "MALFORMED_REQUEST";
        };
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail, WebRequest request) {
        ProblemDetail p = ProblemDetail.forStatus(status);
        p.setType(URI.create(TYPE_BASE + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        p.setTitle(title);
        if (detail != null) {
            p.setDetail(detail);
        }
        p.setProperty("code", code);
        Object id = request.getAttribute(CorrelationIdFilter.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        p.setProperty("correlation_id", id != null ? id : CorrelationIdFilter.resolve(null));
        return p;
    }

    /** {@code legs[0].amount.value} → {@code /legs/0/amount/value} (JSON Pointer, RFC 6901). */
    static String pointer(FieldError e) {
        String path = e.getField().replaceAll("\\[(\\d+)]", ".$1");
        return "/" + path.replace("~", "~0").replace("/", "~1").replace('.', '/');
    }
}
