package com.echoarchive.interoperability.api;

import com.echoarchive.interoperability.infrastructure.security.SsrfProtectionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice(basePackageClasses = {
    InstitutionController.class,
    IntegrationController.class,
    HarvestAndImportController.class,
    ExportAndExternalRefController.class
})
public class InteroperabilityExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setTitle("Access Denied");
        pd.setType(URI.create("https://echoarchive.local/errors/forbidden"));
        return pd;
    }

    @ExceptionHandler(SsrfProtectionException.class)
    public ProblemDetail handleSsrf(SsrfProtectionException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setTitle("Repository URL Blocked by Security Policy");
        pd.setType(URI.create("https://echoarchive.local/errors/ssrf-policy-violation"));
        return pd;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadArg(IllegalArgumentException ex) {
        HttpStatus status = ex.getMessage() != null && ex.getMessage().toLowerCase().contains("not found")
            ? HttpStatus.NOT_FOUND
            : HttpStatus.BAD_REQUEST;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setTitle(status == HttpStatus.NOT_FOUND ? "Resource Not Found" : "Invalid Interoperability Request");
        pd.setType(URI.create("https://echoarchive.local/errors/" + status.name().toLowerCase()));
        return pd;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleState(IllegalStateException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Interoperability State Conflict");
        pd.setType(URI.create("https://echoarchive.local/errors/state-conflict"));
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .findFirst()
            .orElse("Validation failed");
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        pd.setTitle("Request Validation Failed");
        pd.setType(URI.create("https://echoarchive.local/errors/validation-failed"));
        return pd;
    }
}
