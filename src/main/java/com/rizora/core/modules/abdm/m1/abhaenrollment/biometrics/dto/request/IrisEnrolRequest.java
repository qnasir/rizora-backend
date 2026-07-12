package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to enrol a citizen by iris scan.
 * <p>
 * Like the other two biometrics: a single call, no OTP, no txnId — the device's signed capture is
 * the proof.
 */
@Getter
@Setter
public class IrisEnrolRequest {

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "aadhaarNumber is required")
    @Pattern(regexp = "^\\d{12}$", message = "aadhaarNumber must be a 12-digit Aadhaar number")
    private String aadhaarNumber;

    /**
     * The PID block your iris device produced, exactly as it produced it.
     * <p>
     * Send it untouched — it is already encrypted and signed by the device, and we relay it verbatim.
     * <p>
     * Named {@code irisPid} rather than ABDM's own {@code "Pid"}: a field called just "Pid" says
     * nothing about which device it came from, and its capital letter is a trap. We do the renaming.
     */
    @NotBlank(message = "irisPid is required — the PID block from the iris device")
    private String irisPid;

    /**
     * Optional. The mobile the citizen wants ABHA communication on — plaintext, as ABDM expects.
     * Leave it out and ABDM uses the number already linked to the Aadhaar.
     */
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
