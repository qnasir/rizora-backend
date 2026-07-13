package com.rizora.core.modules.abdm.m1.enrolmentretrieval.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.dto.request.RetrieveEnrolmentOtpRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates an enrolment-number retrieval into ABDM's calls. Responses go back untouched.
 * <p>
 * <strong>A mobile-OTP login with one extra word in the scope</strong> — and that word is the entire
 * difference between this flow and verifying a citizen by their mobile number. Same two endpoints, same
 * hint, same OTP system, same body shape. Drop {@code retrieval} and you have simply logged the citizen
 * in; ABDM will not tell you that you meant to do something else.
 * <p>
 * Worth reading beside {@code AbdmFindAbhaGateway}, which is built the same way and behaves the opposite
 * way: it too adds a third scope to a mobile-OTP login, and it <em>drops</em> that scope on the verify.
 * This one keeps it. See {@link AbdmScope#RETRIEVAL}.
 */
@Component
@RequiredArgsConstructor
public class AbdmEnrolmentRetrievalGateway {

    /**
     * Sent identically on <strong>both</strong> halves — ABDM matches the two on it, and a mismatch is
     * reported as a bad OTP rather than as a scope error. Held in one constant so the halves cannot drift
     * apart, and written in ABDM's own order, {@code retrieval} last.
     */
    private static final List<String> SCOPE = List.of(
            AbdmScope.ABHA_LOGIN,
            AbdmScope.MOBILE_VERIFY,
            AbdmScope.RETRIEVAL
    );

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /** Sends an OTP from ABDM's own sender to the citizen's registered mobile. */
    public JsonNode sendOtp(String sessionToken, RetrieveEnrolmentOtpRequest request) {

        String encryptedMobile = abdmEncryptionService.encrypt(request.getMobile(), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                SCOPE,
                AbdmLoginHint.MOBILE,
                encryptedMobile,
                AbdmOtpSystem.ABDM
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
     * Answers the OTP and gets the enrolment back.
     * <p>
     * The {@code token} on this response is a <strong>transaction token</strong>, as it is in the mobile
     * login this flow is built on — not the citizen's ABHA token, however alike the two look. A mobile
     * number can belong to several ABHAs, and nothing here has yet said which.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        String encryptedOtp = abdmEncryptionService.encrypt(request.getOtp(), sessionToken);

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byOtp(
                SCOPE,
                new AbdmLoginVerifyRequest.Otp(request.getTxnId(), encryptedOtp)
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
