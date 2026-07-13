package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start switching a deactivated ABHA back on.
 * <p>
 * No citizen token goes with this — there cannot be one. See the controller.
 */
@Getter
@Setter
public class ReactivateOtpRequest {

    /**
     * The citizen's 14-digit ABHA number — the deactivated one. Plaintext; we encrypt it before it leaves
     * us, and hyphens are accepted.
     */
    @NotBlank(message = "abhaNumber is required — the deactivated ABHA to switch back on")
    @AbhaNumber
    private String abhaNumber;

    /**
     * Who should send the OTP: {@code AADHAAR} or {@code ABDM} — and therefore which phone rings.
     * <p>
     * {@code AADHAAR} reaches the mobile behind the citizen's Aadhaar, which they may no longer hold;
     * {@code ABDM} reaches the one registered against their ABHA.
     * <p>
     * <strong>Send the same value to the verify step.</strong> The channel decides the scope as well as the
     * OTP system, and ABDM matches the two halves of the transaction on the scope.
     */
    @NotNull(message = "otpChannel is required — AADHAAR (to the Aadhaar-linked phone) or ABDM"
            + " (to the ABHA-registered phone)")
    private OtpChannel otpChannel;
}
