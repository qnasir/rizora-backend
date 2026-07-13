package com.rizora.core.modules.abdm.m1.benefit.demoauth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to enrol a citizen by demographic authentication.
 * <p>
 * <strong>Every field here is matched against UIDAI's record, not merely stored.</strong> That is what
 * makes this an authentication at all: there is no OTP and no fingerprint, so the citizen's details
 * <em>are</em> the credential. A middle name they never registered, or a date typed the way your form
 * likes rather than the way Aadhaar holds it, is not a cosmetic difference here — it is a failed match.
 * <p>
 * We do not validate the shapes of these values beyond requiring the identity-critical ones, and that is
 * deliberate: the formats are UIDAI's, they are not published for us to encode, and a pattern invented
 * here could only reject something ABDM would have accepted.
 */
@Getter
@Setter
public class DemoAuthEnrolRequest {

    /**
     * The benefit scheme this enrolment is for. Relayed to ABDM in their {@code Benefit-Name} header —
     * note the hyphen, which is not the underscore the link and search calls use.
     */
    @NotBlank(message = "benefitName is required — the benefit scheme this enrolment is for")
    private String benefitName;

    /** The citizen's 12-digit Aadhaar number, plaintext. We RSA-encrypt it before it leaves us. */
    @NotBlank(message = "aadhaarNumber is required")
    private String aadhaarNumber;

    /**
     * The citizen's full name, <strong>exactly as Aadhaar holds it</strong>. Matched, not stored.
     */
    @NotBlank(message = "name is required — exactly as it appears on the Aadhaar, since it is matched"
            + " against UIDAI's record rather than merely recorded")
    private String name;

    /** The citizen's gender, in ABDM's vocabulary. Matched against UIDAI. */
    @NotBlank(message = "gender is required")
    private String gender;

    /**
     * The citizen's date of birth, in the format ABDM expects.
     * <p>
     * We relay this string untouched and do not parse it. ABDM's sample supplies it as a variable with no
     * example value, so there is no format here for us to enforce without guessing at one — and guessing
     * would turn their rejection into ours, which is the worse of the two errors.
     */
    @NotBlank(message = "dateOfBirth is required")
    private String dateOfBirth;

    /** The mobile to reach the citizen on. Optional as far as we are concerned; ABDM has the last word. */
    private String mobile;

    /** The citizen's address. Optional here; matched by UIDAI if sent. */
    private String address;

    private String pincode;

    private String districtCode;

    private String stateCode;

    /**
     * The citizen's photo, Base64-encoded and <strong>not encrypted</strong>.
     * <p>
     * Unlike the Aadhaar number beside it, this one cannot be sealed: RSA-OAEP under ABDM's 4096-bit key
     * carries 470 bytes of plaintext, and no photograph is 470 bytes. It is not an oversight, and it is
     * not something to "fix" by encrypting it — that would produce a body ABDM cannot read.
     */
    private String profilePhoto;
}
