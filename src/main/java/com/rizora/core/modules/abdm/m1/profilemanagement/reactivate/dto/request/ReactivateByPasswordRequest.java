package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to switch a deactivated ABHA back on using the citizen's password.
 * <p>
 * One call, and the citizen is back — with a token in the response. No OTP, no transaction.
 */
@Getter
@Setter
public class ReactivateByPasswordRequest {

    /**
     * The citizen's 14-digit ABHA number.
     * <p>
     * <strong>This one goes to ABDM in plaintext</strong>, unlike the OTP route's, where the same number is
     * RSA-encrypted into {@code loginId}. That is ABDM's design, not an oversight of ours: their password
     * block names it {@code ABHANumber} and takes it in the clear, exactly as the ordinary
     * password login does. Hyphens are accepted; we strip them.
     */
    @NotBlank(message = "abhaNumber is required — the deactivated ABHA to switch back on")
    @AbhaNumber
    private String abhaNumber;

    /** The citizen's ABHA password, plaintext. We RSA-encrypt it before it leaves us and never log it. */
    @NotBlank(message = "password is required — the citizen's ABHA password")
    private String password;
}
