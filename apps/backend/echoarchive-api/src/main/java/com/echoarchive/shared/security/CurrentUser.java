package com.echoarchive.shared.security;

import java.lang.annotation.*;

/**
 * Annotation to inject current authenticated user details into controller methods
 */
@Target({ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUser {
}