package com.echoarchive.analytics.api;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsConflictException;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsNotFoundException;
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

@RestControllerAdvice(basePackageClasses = {
    OrganizationAnalyticsController.class,
    PlatformAnalyticsController.class,
    PublicAnalyticsController.class,
    ReportController.class,
    AnalyticsEventController.class
})
public class AnalyticsExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN, "urn:echoarchive:analytics:forbidden", "Access Denied", ex.getMessage(), req);
    }

    @ExceptionHandler(AnalyticsNotFoundException.class)
    public ProblemDetail handleNotFound(AnalyticsNotFoundException ex, HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, "urn:echoarchive:analytics:not-found", "Resource Not Found", ex.getMessage(), req);
    }

    @ExceptionHandler({AnalyticsConflictException.class, IllegalStateException.class})
    public ProblemDetail handleConflict(RuntimeException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, "urn:echoarchive:analytics:conflict", "Conflict", ex.getMessage(), req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:analytics:bad-request", "Invalid Request", ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .findFirst()
            .orElse("Validation failed");
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:analytics:validation", "Validation Error", msg, req);
    }

    private ProblemDetail problem(HttpStatus status, String type, String title, String detail, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(type));
        pd.setTitle(title);
        pd.setInstance(URI.create(req.getRequestURI()));
        pd.setProperty("timestamp", Instant.now().toString());
        pd.setProperty("correlationId", UUID.randomUUID().toString());
        return pd;
    }
}
