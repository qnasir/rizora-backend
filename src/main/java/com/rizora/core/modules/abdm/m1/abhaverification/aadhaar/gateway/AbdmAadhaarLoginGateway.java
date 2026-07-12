package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.dto.request.AadhaarSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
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
 * Translates a verification-by-Aadhaar into ABDM's calls. Responses go back untouched.
 * <p>
 * Worth reading beside the ABHA-number flow's Aadhaar-OTP method, because on the wire the two are
 * <em>almost the same call</em>. Identical scope, identical OTP system, identical endpoints. The only
 * field that differs in the entire request is the {@code loginHint} — {@code aadhaar} here against
 * {@code abha-number} there — and it changes what the {@code loginId} beside it is understood to be.
 * <p>
 * That is the third flow in this section whose meaning rests entirely on the hint. It is why
 * {@link AbdmLoginHint} and {@link AbdmOtpSystem} are separate vocabularies and neither is derived from
 * the other: pair them, and these two calls become indistinguishable.
 */
@Component
@RequiredArgsConstructor
public class AbdmAadhaarLoginGateway {

    /**
     * Sent on both halves of the login, and must be identical on each — ABDM matches the two on it.
     * Read from one constant rather than retyped, because a mismatch is not reported as a scope problem:
     * the OTP simply fails to verify.
     */
    private static final List<String> SCOPE = List.of(AbdmScope.ABHA_LOGIN, AbdmScope.AADHAAR_VERIFY);

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /** Opens the verification: a UIDAI OTP to the mobile linked to this Aadhaar. */
    public JsonNode sendOtp(String sessionToken, AadhaarSendOtpRequest request) {

        String encryptedAadhaar = abdmEncryptionService.encrypt(request.getAadhaarNumber(), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                SCOPE,
                AbdmLoginHint.AADHAAR,
                encryptedAadhaar,
                AbdmOtpSystem.AADHAAR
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
     * Answers the OTP and, if it is right, gets the citizen's ABHA token back.
     * <p>
     * Two calls, not three: unlike a mobile number, an Aadhaar identifies exactly one ABHA, so there is
     * nothing to choose between and no transaction token in the middle. The {@code token} here is the
     * citizen's.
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
