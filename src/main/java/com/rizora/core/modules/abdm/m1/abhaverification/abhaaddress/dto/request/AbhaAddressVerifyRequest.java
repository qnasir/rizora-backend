package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request;

import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to close a verification by ABHA address.
 * <p>
 * One of {@link #otp} and {@link #pid} is required, and {@link #authMethod} decides which — a code for
 * the OTP methods, a device capture for the biometric ones. Sending the wrong one, or both, is rejected
 * here with a message naming the field, rather than by ABDM with one that does not.
 */
@Getter
@Setter
public class AbhaAddressVerifyRequest {

    /** The transaction the challenge was opened against. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the challenge was opened")
    private String txnId;

    /**
     * The same method the challenge was opened with. It decides the scope, and ABDM matches the two
     * halves of the transaction on it.
     */
    @NotNull(message = "authMethod is required — the same one the challenge was opened with")
    private AbhaAddressAuthMethod authMethod;

    /** The 6-digit code, plaintext — for the OTP methods only. We encrypt it before it leaves us. */
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the citizen")
    private String otp;

    /**
     * The PID block your device produced — for the biometric methods only.
     * <p>
     * Send it untouched: it is already encrypted and signed by the device, and we relay it verbatim.
     * Encrypting it again destroys it, and ABDM's rejection will not say so.
     * <p>
     * One field for every biometric, because ABDM puts the value under a different key for each
     * ({@code fingerPrintAuthPid}, {@code faceAuthPid}, {@code irisAuthPid}) and the method already tells
     * us which. You send the bytes; we pick the key.
     */
    private String pid;
}
