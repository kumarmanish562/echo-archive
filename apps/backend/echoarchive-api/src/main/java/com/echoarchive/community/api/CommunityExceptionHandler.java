package com.echoarchive.community.api;

import com.echoarchive.community.domain.model.CommunityConflictException;
import com.echoarchive.community.domain.model.CommunityNotFoundException;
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
    CommunityProfileController.class,
    DiscussionController.class,
    AnnotationController.class,
    ContributionController.class,
    ReviewController.class,
    ReportController.class,
    NotificationController.class
})
public class CommunityExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex, HttpServletRequest req) {
        return problem(HttpStatus.FORBIDDEN, "urn:echoarchive:community:forbidden", "Access Denied", ex.getMessage(), req);
    }

    @ExceptionHandler(CommunityNotFoundException.class)
    public ProblemDetail handleNotFound(CommunityNotFoundException ex, HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, "urn:echoarchive:community:not-found", "Resource Not Found", ex.getMessage(), req);
    }

    @ExceptionHandler({CommunityConflictException.class, IllegalStateException.class})
    public ProblemDetail handleConflict(RuntimeException ex, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, "urn:echoarchive:community:conflict", "Conflict", ex.getMessage(), req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:community:bad-request", "Invalid Request", ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .findFirst()
            .orElse("Validation failed");
        return problem(HttpStatus.BAD_REQUEST, "urn:echoarchive:community:validation", "Validation Error", msg, req);
    }

    private ProblemDetail problem(HttpStatus status, String type, String title, String detail, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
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
