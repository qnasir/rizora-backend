package com.rizora.core.modules.abdm.m1.profilemanagement.password.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.abdm.AbdmChangePasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ChangePasswordRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * The password change that is authorised by the old password rather than by an OTP.
 * <p>
 * One call. It posts to {@code /profile/account/verify} — the same endpoint that answers an OTP — with
 * {@code authMethods: ["password"]} and a block ABDM also calls {@code password}. The <em>scope</em> is the
 * only thing that says a password is being replaced rather than checked:
 * <pre>
 *   password-verify  → prove this password, so the citizen can log in   (/profile/login/verify)
 *   change-password  → replace it                                        (/profile/account/verify)
 * </pre>
 * <p>
 * The OTP route to the same outcome does not live here — it is the ordinary account-OTP dance, run under
 * a password purpose, and it goes through {@code AbdmProfileAccountOtpGateway} like the others.
 */
@Component
@RequiredArgsConstructor
public class AbdmSetPasswordGateway {

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Replaces the password, on the authority of the old one.
     * <p>
     * All three fields are RSA-encrypted. That includes {@code oldPassword}, which is the closest thing to
     * a credential in this request — it is what stands in for an OTP here, so it is the one field whose
     * exposure would let somebody else change a citizen's password.
     * <p>
     * {@code confirmPassword} is sent only when the caller supplied it. ABDM's two samples disagree about
     * whether it belongs, so we reproduce whichever the caller meant rather than picking a winner.
     */
    public JsonNode changeWithOldPassword(
            String sessionToken,
            String abhaToken,
            ChangePasswordRequest request
    ) {

        String confirmPassword = StringUtils.hasText(request.getConfirmPassword())
                ? abdmEncryptionService.encrypt(request.getConfirmPassword(), sessionToken)
                : null;

        AbdmChangePasswordRequest abdmRequest = AbdmChangePasswordRequest.of(
                new AbdmChangePasswordRequest.Password(
                        abdmEncryptionService.encrypt(request.getOldPassword(), sessionToken),
                        abdmEncryptionService.encrypt(request.getNewPassword(), sessionToken),
                        confirmPassword
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }
}
