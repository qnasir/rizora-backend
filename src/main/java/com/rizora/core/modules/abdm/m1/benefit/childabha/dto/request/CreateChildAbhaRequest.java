package com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to create an ABHA for a child.
 * <p>
 * <strong>Nothing in this body identifies the child, because nothing can.</strong> A newborn has no
 * Aadhaar, no fingerprint and no mobile. The authority for the whole call is the <em>parent's</em> ABHA
 * token, sent in {@code X-ABHA-Token} — the parent has already proved who they are, and the child is
 * created underneath them.
 * <p>
 * So there is nothing to encrypt here. Not one field.
 */
@Getter
@Setter
public class CreateChildAbhaRequest {

    /** The benefit scheme this enrolment is for. Relayed in ABDM's hyphenated {@code Benefit-Name}. */
    @NotBlank(message = "benefitName is required — the benefit scheme this child is being enrolled for")
    private String benefitName;

    /** The child's name. */
    @NotBlank(message = "name is required — the child's name")
    private String name;

    /** The child's gender, in ABDM's vocabulary. */
    @NotBlank(message = "gender is required")
    private String gender;

    /**
     * The day of the child's birth.
     * <p>
     * Three fields, not one date. That is ABDM's — and note that the call which <em>updates</em> this same
     * child takes the identical date as a single {@code dob} string instead. We copy each as they have it
     * rather than inventing a common shape they would not accept.
     */
    @NotBlank(message = "dayOfBirth is required — e.g. 5")
    @Pattern(regexp = "^\\d{1,2}$", message = "dayOfBirth must be the day of the month, e.g. 5 or 05")
    private String dayOfBirth;

    /** The month of the child's birth. See {@link #dayOfBirth} on why the date is split in three. */
    @NotBlank(message = "monthOfBirth is required — e.g. 3")
    @Pattern(regexp = "^\\d{1,2}$", message = "monthOfBirth must be the month, e.g. 3 or 03")
    private String monthOfBirth;

    /** The year of the child's birth. */
    @NotBlank(message = "yearOfBirth is required — e.g. 2024")
    @Pattern(regexp = "^\\d{4}$", message = "yearOfBirth must be a four-digit year, e.g. 2024")
    private String yearOfBirth;

    /**
     * Whether the parent consented to this ABHA being created.
     * <p>
     * <strong>Required, and required to be true</strong> — that rule is ours, not ABDM's. Their field
     * accepts a value; we accept only one of them. A child's health identity created without the parent
     * having agreed to it is not a thing any hospital should be able to ask us for by leaving a flag
     * unset, and making the caller state it explicitly is the point: it is the only record that the
     * question was ever asked.
     * <p>
     * If ABDM ever means something by {@code false}, this is a one-line relaxation. Until then, refusing
     * is the safer of the two ways to be wrong.
     */
    @NotNull(message = "parentConsent is required — the parent must have agreed to this ABHA being created")
    @AssertTrue(message = "parentConsent must be true — a child's ABHA cannot be created without the"
            + " parent's consent, and Rizora will not send this call without it")
    private Boolean parentConsent;

    /** The child's ABHA password. Optional — ABDM's own sample leaves it empty. */
    private String password;

    /** The child's photo, Base64-encoded and not encrypted. Optional. */
    private String profilePhoto;
}
