package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm;

import java.util.List;

/**
 * ABDM's body for {@code POST /profile/account/request/emailVerificationLink}.
 * <p>
 * Shaped like the send-OTP body but with no {@code txnId} — the citizen is identified by their ABHA
 * token in the {@code X-token} header instead of by an open transaction, so it gets its own record
 * rather than reusing one that would carry a meaningless empty field.
 *
 * @param scope     what the verification is for
 * @param loginHint what {@code loginId} holds — {@code email} here
 * @param loginId   the email address, RSA-encrypted and Base64-encoded
 * @param otpSystem which system sends the link
 */
public record AbdmEmailVerificationLinkRequest(
        List<String> scope,
        String loginHint,
        String loginId,
        String otpSystem
) {
}
