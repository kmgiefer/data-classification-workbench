package com.kmgiefer.workbench.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;

/** Rejects text containing NUL, which PostgreSQL cannot store. */
@Pattern(regexp = "[^\\x00]*", message = "must not contain null characters")
@Constraint(validatedBy = {})
@Target({ ElementType.PARAMETER, ElementType.FIELD, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
public @interface NoNullCharacters {

	String message() default "must not contain null characters";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
