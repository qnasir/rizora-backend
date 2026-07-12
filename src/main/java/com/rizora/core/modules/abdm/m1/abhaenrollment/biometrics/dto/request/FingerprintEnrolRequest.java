package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to enrol a citizen by fingerprint.
 * <p>
 * No txnId, and no OTP step before it: the device's signed capture <em>is</em> the proof, so this is
 * a single call rather than a challenge and an answer.
 */
@Getter
@Setter
public class FingerprintEnrolRequest {

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "aadhaarNumber is required")
    @Pattern(regexp = "^\\d{12}$", message = "aadhaarNumber must be a 12-digit Aadhaar number")
    private String aadhaarNumber;

    /**
     * The PID block your fingerprint device produced, exactly as it produced it.
     * <p>
     * Send it untouched. It is already encrypted and signed by the device under UIDAI's rules, and
     * we relay it verbatim — we do <em>not</em> encrypt it again, which would destroy it.
     */
    @NotBlank(message = "fingerPrintAuthPid is required — the PID block from the fingerprint device")
    private String fingerPrintAuthPid;

    /**
     * Optional. The mobile the citizen wants ABHA communication on — plaintext, as ABDM expects.
     * Leave it out and ABDM uses the number already linked to the Aadhaar.
     */
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
