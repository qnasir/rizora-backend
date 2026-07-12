package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to enrol a citizen by face capture.
 * <p>
 * Like the fingerprint enrolment: a single call, no OTP, no txnId — the device's signed capture is
 * the proof.
 */
@Getter
@Setter
public class FaceEnrolRequest {

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "aadhaarNumber is required")
    @Pattern(regexp = "^\\d{12}$", message = "aadhaarNumber must be a 12-digit Aadhaar number")
    private String aadhaarNumber;

    /**
     * The PID block your RD-compliant face device produced, exactly as it produced it.
     * <p>
     * Send it untouched. It is already encrypted and signed by the device, and we relay it verbatim —
     * we do <em>not</em> encrypt it again, which would destroy it.
     */
    @NotBlank(message = "rdPidData is required — the PID block from the face capture device")
    private String rdPidData;

    /**
     * Optional. The mobile the citizen wants ABHA communication on — plaintext, as ABDM expects.
     * Leave it out and ABDM uses the number already linked to the Aadhaar.
     */
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
