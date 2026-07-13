package com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to change a citizen's password when the citizen knows the current one.
 * <p>
 * <strong>The old password is what authorises the change.</strong> There is no OTP on this route and no
 * second step: one call, and the password is replaced. If the citizen has forgotten it, this is not the
 * route to use — send them round the OTP one instead.
 * <p>
 * Every field here is RSA-encrypted before it leaves us. None of them is ever logged.
 */
@Getter
@Setter
public class ChangePasswordRequest {

    /** The password being replaced. This is the authorisation for the whole call. */
    @NotBlank(message = "oldPassword is required — it is what authorises this change, in place of an OTP")
    private String oldPassword;

    /** The password being set. */
    @NotBlank(message = "newPassword is required")
    private String newPassword;

    /**
     * The new password again, if you want us to check it before ABDM does.
     * <p>
     * <strong>Optional, and ABDM's own two samples disagree about it</strong> — one sends it, one does not.
     * So we send it only when you do, and each caller reproduces whichever of their samples they meant.
     * <p>
     * When present, we check it matches {@link #newPassword} and refuse the call if it does not. That check
     * is ours, not ABDM's: a mismatch is unambiguously a caller mistake, and catching it here costs one
     * comparison rather than a round trip and an error message about a password nobody can read.
     */
    private String confirmPassword;
}
