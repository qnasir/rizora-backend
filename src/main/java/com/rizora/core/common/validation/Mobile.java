package com.rizora.core.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * An Indian mobile number: ten digits, no country code.
 * <p>
 * ABDM takes the bare ten digits everywhere — never {@code +91}, never a leading zero. One rule, one place.
 * <p>
 * Null is valid, as with any {@link Pattern}. Whether the field is required is said with {@code @NotBlank}.
 */
@Documented
@Pattern(regexp = "^\\d{10}$", message = "mobile must be a 10-digit Indian mobile number")
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface Mobile {

    String message() default "mobile must be a 10-digit Indian mobile number";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
