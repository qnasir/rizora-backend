package com.rizora.core.modules.abdm.m1.findabha.dto.request;

import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to answer the challenge and finish finding the ABHA.
 * <p>
 * One of {@link #otp} and {@link #pid} is required, and which one is decided by {@link #authMethod} —
 * a code for the OTP methods, a device capture for the biometric ones. Sending the wrong one, or both,
 * is rejected here with a message naming the field, rather than by ABDM with one that does not.
 */
@Getter
@Setter
public class FindAbhaVerifyRequest {

    /** The transaction the challenge opened — ABDM's response to the previous call carried a new one. */
    @NotBlank(message = "txnId is required — use the one returned when the challenge was opened")
    private String txnId;

    /** The same method the challenge was opened with. It decides the scope and the auth block. */
    @NotNull(message = "authMethod is required — the same one the challenge was opened with")
    private FindAbhaAuthMethod authMethod;

    /**
     * The 6-digit code, plaintext — for {@code MOBILE_OTP} and {@code AADHAAR_OTP} only.
     * <p>
     * We encrypt it before it leaves us. Never send ciphertext.
     */
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the citizen's mobile")
    private String otp;

    /**
     * The PID block your device produced — for {@code FINGERPRINT}, {@code FACE} and {@code IRIS} only.
     * <p>
     * Send it untouched: it is already encrypted and signed by the device, and we relay it verbatim.
     * Encrypting it again destroys it, and ABDM's rejection will not say so.
     * <p>
     * One field for all three biometrics here, unlike the verification flows — because ABDM puts the
     * value under a different key for each ({@code fingerPrintAuthPid}, {@code faceAuthPid},
     * {@code irisAuthPid}) and the method already tells us which. You send the bytes; we pick the key.
     */
    private String pid;
}
