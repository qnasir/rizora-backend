package com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request;

import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to change a citizen's password by OTP, when the citizen no longer knows the old
 * one.
 * <p>
 * <strong>The new password is sent here, on the first call — not on the second.</strong> That is ABDM's
 * design and it surprises everyone: the password rides in their {@code loginId} field, they hold it against
 * the transaction, and the OTP that follows is what commits it. The verify step carries only the code.
 * <p>
 * So if the citizen never answers the OTP, nothing changes. And if they do, the password they get is the
 * one sent <em>here</em> — there is no opportunity to correct it in between.
 */
@Getter
@Setter
public class ForgotPasswordOtpRequest {

    /** The password being set. RSA-encrypted before it leaves us, and never logged. */
    @NotBlank(message = "newPassword is required — and note it is sent now, not with the OTP")
    private String newPassword;

    /**
     * Who should send the OTP: {@code AADHAAR} or {@code ABDM} — and therefore which phone rings.
     * <p>
     * Not a formality. {@code AADHAAR} sends it to the mobile behind the citizen's Aadhaar, which they may
     * no longer hold; {@code ABDM} sends it to the one registered against their ABHA. A citizen who has
     * changed numbers can complete one of these routes and not the other.
     */
    @NotNull(message = "otpChannel is required — AADHAAR (to the Aadhaar-linked phone) or ABDM"
            + " (to the ABHA-registered phone)")
    private OtpChannel otpChannel;
}
