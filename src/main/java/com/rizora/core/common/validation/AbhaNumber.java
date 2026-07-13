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
 * A citizen's ABHA number: 14 digits, hyphenated or not.
 * <p>
 * <strong>The shape of an ABHA number is one rule, and it lives here.</strong> Before this annotation it
 * was copy-pasted into twelve request objects — the same regex, the same message, twelve times — which
 * meant that the day India lengthens the number, or ABDM starts accepting a new form, twelve files have to
 * change, and any one of them missed rejects a real citizen with a message insisting the opposite.
 * <p>
 * Both printed forms are accepted, because both are what a hospital is reading off a card:
 * {@code 91-1234-1234-1234} and {@code 91123412341234}. Settling on the single form ABDM wants is a
 * different job and belongs to {@code AbhaNumberFormat} — a validator says whether a value is
 * <em>allowed</em>; that says what it <em>becomes</em>. Keeping the two apart is why hospitals may send us
 * either and ABDM only ever sees one.
 * <p>
 * Null is valid, as with any {@link Pattern}: whether the field is <em>required</em> is a separate
 * question, and the fields that are say so with {@code @NotBlank} beside this one.
 */
@Documented
@Pattern(
        regexp = "^\\d{2}-?\\d{4}-?\\d{4}-?\\d{4}$",
        message = "abhaNumber must be a 14-digit ABHA number, with or without hyphens"
                + " (e.g. 91-1234-1234-1234 or 91123412341234)"
)
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface AbhaNumber {

    String message() default "abhaNumber must be a 14-digit ABHA number, with or without hyphens"
            + " (e.g. 91-1234-1234-1234 or 91123412341234)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
