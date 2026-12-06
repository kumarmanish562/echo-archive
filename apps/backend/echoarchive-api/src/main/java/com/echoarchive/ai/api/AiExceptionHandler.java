package com.echoarchive.ai.api;

import com.echoarchive.ai.domain.model.AiProviderException;
import com.echoarchive.ai.domain.model.AiResourceNotFoundException;
import com.echoarchive.ai.domain.model.TooManyRequestsException;
import com.echoarchive.ai.infrastructure.llm.SensitiveDataRedactor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * RFC 9457 ProblemDetail error handler for all AI Discovery endpoints.
 * Ensures sensitive archive text or provider secrets never leak in error bodies.
 */
@RestControllerAdvice(basePackageClasses = {
    AiConversationController.class,
    AiMessageController.class,
    AiFeedbackController.class,
    AiAdminController.class
})
public class AiExceptionHandler {

    private final SensitiveDataRedactor redactor = new SensitiveDataRedactor();

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "urn:echoarchive:ai:forbidden", "Access Denied",
            ex.getMessage(), request);
    }

    @ExceptionHandler(AiResourceNotFoundException.class)
    public ProblemDetail handleNotFound(AiResourceNotFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "urn:echoarchive:ai:not-found", "Resource Not Found",
            ex.getMessage(), request);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ProblemDetail handleRateLimit(TooManyRequestsException ex, HttpServletRequest request) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "urn:echoarchive:ai:rate-limited", "Rate Limit Exceeded",
            ex.getMessage(), request);
    }

    @ExceptionHandler(AiProviderException.class)
    public ProblemDetail handleProviderError(AiProviderException ex, HttpServletRequest request) {
        HttpStatus status = ex.isTimeout() ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE;
        ProblemDetail pd = problem(status, "urn:echoarchive:ai:provider-error", "AI Provider Error",
            ex.getMessage(), request);
        pd.setProperty("errorCode", ex.getErrorCode());
        return pd;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:ai:bad-request", "Invalid Request",
            ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .findFirst()
            .orElse("Request validation failed");
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:ai:validation-error", "Validation Error", msg, request);
    }

    private ProblemDetail problem(HttpStatus status, String type, String title, String detail, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, redactor.redactForLogs(detail));
        pd.setType(URI.create(type));
        pd.setTitle(title);
        if (req != null) {
            pd.setInstance(URI.create(req.getRequestURI()));
            String corrId = req.getHeader("X-Correlation-Id");
            pd.setProperty("correlationId", corrId != null && !corrId.isBlank() ? corrId : UUID.randomUUID().toString());
        }
        pd.setProperty("timestamp", Instant.now().toString());
        return pd;
    }
}
