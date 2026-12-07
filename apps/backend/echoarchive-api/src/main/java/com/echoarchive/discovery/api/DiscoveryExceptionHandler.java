package com.echoarchive.discovery.api;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.DiscoveryConflictException;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DiscoveryNotFoundException;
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
 * RFC 9457 ProblemDetail error handler for Cultural Timeline & Geospatial Discovery APIs.
 */
@RestControllerAdvice(basePackageClasses = {
    GeographicDiscoveryController.class,
    RegionalDiscoveryController.class,
    TimelineDiscoveryController.class,
    CulturalRelationshipController.class,
    CombinedDiscoveryController.class
})
public class DiscoveryExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN, "urn:echoarchive:discovery:forbidden", "Access Denied", ex.getMessage(), req);
    }

    @ExceptionHandler(DiscoveryNotFoundException.class)
    public ProblemDetail handleNotFound(DiscoveryNotFoundException ex, HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, "urn:echoarchive:discovery:not-found", "Resource Not Found", ex.getMessage(), req);
    }

    @ExceptionHandler({DiscoveryConflictException.class, IllegalStateException.class})
    public ProblemDetail handleConflict(RuntimeException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, "urn:echoarchive:discovery:conflict", "Conflict", ex.getMessage(), req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:discovery:bad-request", "Invalid Request", ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .findFirst()
            .orElse("Validation failed");
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:discovery:validation", "Validation Error", msg, req);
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
