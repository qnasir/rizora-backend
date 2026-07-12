package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * The citizen's driving-licence details, sent once their mobile has been proven.
 * <p>
 * Nothing here is encrypted — unlike the Aadhaar flow, ABDM takes the licence number and the
 * citizen's details in plaintext.
 */
@Getter
@Setter
public class CreateEnrolmentNumberRequest {

    /** The enrolment in progress — from the verify-OTP step. */
    @NotBlank(message = "txnId is required — use the one from the enrolment already in progress")
    private String txnId;

    /** The licence number. ABDM calls this {@code documentId}; we set the document type for you. */
    @NotBlank(message = "drivingLicenceNumber is required")
    private String drivingLicenceNumber;

    @NotBlank(message = "firstName is required")
    private String firstName;

    private String middleName;

    /** Optional: single-name citizens are common, and ABDM accepts an enrolment without one. */
    private String lastName;

    /**
     * Passed to ABDM verbatim — we do not reformat or re-validate it, because the rules are theirs
     * and rejecting a date they would have accepted is worse than relaying their answer.
     */
    @NotBlank(message = "dob is required")
    private String dob;

    /** Passed to ABDM verbatim, for the same reason as {@link #dob}. */
    @NotBlank(message = "gender is required")
    private String gender;

    /** The licence, base64-encoded. Send the image bytes; we do not resize or re-encode. */
    @NotBlank(message = "frontSidePhoto is required — a base64-encoded image of the licence")
    private String frontSidePhoto;

    private String backSidePhoto;

    private String address;

    private String state;

    private String district;

    /** {@code @Pattern} ignores null, so this only bites when a pin code is actually sent. */
    @Pattern(regexp = "^\\d{6}$", message = "pinCode must be a 6-digit Indian PIN code")
    private String pinCode;
}
