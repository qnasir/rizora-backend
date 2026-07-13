package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.ReactivationOtpMethod;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateVerifyRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Switching a deactivated ABHA back on. Responses go back to the caller untouched.
 * <p>
 * <strong>This is a login, and the whole module hangs on that.</strong> Set it beside the deactivation it
 * undoes and almost nothing matches:
 * <pre>
 *   de-activate → ["abha-profile", "de-activate"]                  /profile/account/verify   needs X-token
 *   re-activate → ["abha-login", "aadhaar-verify", "re-activate"]  /profile/login/verify     no token at all
 * </pre>
 * Different endpoints, a different root scope, and — the part that matters — <strong>no citizen
 * token</strong>. There cannot be one: a citizen whose ABHA is switched off holds no valid token for it, so
 * reactivating has to <em>be</em> an authentication rather than an action taken by an authenticated person.
 * The verify hands back the token they could not have had.
 * <p>
 * Which also means this gateway must never be given an {@code X-token} "for consistency" with its
 * neighbours. It would be sending a credential the citizen cannot possess.
 * <p>
 * The third scope, {@code re-activate}, is <strong>kept on the verify</strong> — like {@code retrieval},
 * unlike {@code search-abha}, which the find-ABHA flow drops. Three flows built the same way; two rules.
 */
@Component
@RequiredArgsConstructor
public class AbdmReactivateAbhaGateway {

    /**
     * The password route has no OTP, so no {@link ReactivationOtpMethod} names its scope. It narrows
     * {@code abha-login} with {@code password-verify}, as any password login does — plus the word that
     * makes it a reactivation.
     */
    private static final List<String> PASSWORD_SCOPE = List.of(
            AbdmScope.ABHA_LOGIN,
            AbdmScope.PASSWORD_VERIFY,
            AbdmScope.RE_ACTIVATE
    );

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Sends the OTP. Nothing is reactivated yet.
     * <p>
     * The ABHA number is RSA-encrypted into {@code loginId} here — and is <em>not</em> on the password
     * route, where ABDM takes the same number in the clear. Both are theirs; see
     * {@link #reactivateWithPassword}.
     */
    public JsonNode sendOtp(
            String sessionToken,
            ReactivationOtpMethod method,
            ReactivateOtpRequest request
    ) {

        String encryptedAbhaNumber = abdmEncryptionService.encrypt(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber()), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                method.scope(),
                AbdmLoginHint.ABHA_NUMBER,
                encryptedAbhaNumber,
                method.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Answers the OTP. The ABHA is switched back on, and ABDM's response carries the citizen's token.
     * <p>
     * The scope is read from the same {@link ReactivationOtpMethod} that sent the code, so the two halves
     * cannot disagree.
     */
    public JsonNode verifyOtp(
            String sessionToken,
            ReactivationOtpMethod method,
            ReactivateVerifyRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byOtp(
                method.scope(),
                new AbdmLoginVerifyRequest.Otp(
                        request.getTxnId(),
                        abdmEncryptionService.encrypt(request.getOtp(), sessionToken)
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Switches the ABHA back on with the citizen's password. One call, and the response carries their token.
     * <p>
     * <strong>The ABHA number goes in plaintext here.</strong> Not an oversight, and not something to
     * "fix": ABDM's password block names it {@code ABHANumber} and takes it in the clear, exactly as the
     * ordinary password login does — while the OTP route above seals the identical number under RSA. Two
     * routes, one number, two treatments, both ABDM's.
     * <p>
     * Only the password is encrypted.
     */
    public JsonNode reactivateWithPassword(
            String sessionToken,
            ReactivateByPasswordRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byPassword(
                PASSWORD_SCOPE,
                new AbdmLoginVerifyRequest.Password(
                        AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                        abdmEncryptionService.encrypt(request.getPassword(), sessionToken)
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
