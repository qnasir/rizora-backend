package com.rizora.core.modules.abdm.m1.abhaverification.mobile.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.MobileSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.SelectAbhaRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyUserRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates a verification-by-mobile-number into ABDM's calls. Responses go back untouched.
 * <p>
 * Three calls rather than two, and the extra one is the whole character of this flow: a mobile number
 * can be registered against <strong>several ABHAs</strong>. Answering the OTP proves the citizen holds
 * the phone but not which account they meant, so ABDM's verify step hands back a list and a transaction
 * token instead of a citizen's token. A third call names the ABHA and turns one into the other.
 */
@Component
@RequiredArgsConstructor
public class AbdmMobileLoginGateway {

    /** Sent on both halves of the login, and must be identical on each. */
    private static final List<String> SCOPE = List.of(AbdmScope.ABHA_LOGIN, AbdmScope.MOBILE_VERIFY);

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Opens the verification: an OTP from ABDM's own sender to the number given.
     * <p>
     * Note the scope is the same {@code abha-login, mobile-verify} the ABHA-number flow's mobile-OTP
     * method uses. Only the {@code loginHint} tells the two apart — {@code mobile} here against
     * {@code abha-number} there — which is exactly why the hint and the OTP system are separate fields
     * and neither is derived from the other.
     */
    public JsonNode sendOtp(String sessionToken, MobileSendOtpRequest request) {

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
     * Answers the OTP.
     * <p>
     * <strong>What comes back is not a citizen's token</strong>, however much it looks like one — ABDM
     * returns it in the same {@code token} field the ABHA-number flows return the real thing in. Here it
     * is a <em>transaction</em> token: the OTP is answered, but the mobile may belong to several ABHAs
     * and none of them has been chosen yet. It is only good for {@link #selectAbha}.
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

    /**
     * Names which ABHA the login was for, and gets that citizen's token back at last.
     * <p>
     * The transaction token rides in ABDM's {@code T-token} header, not in the body —
     * {@link AbdmTokens#sessionAndTransaction} is what puts it there, and using
     * {@link AbdmTokens#sessionAndAbha} by mistake would put it in {@code X-token}, where ABDM would
     * reject it without saying which header was wrong.
     * <p>
     * The ABHA number is plaintext: it is a choice among accounts ABDM already listed for us, not a
     * secret. Encrypting it would only make the choice unreadable.
     */
    public JsonNode selectAbha(String sessionToken, String transactionToken, SelectAbhaRequest request) {

        AbdmLoginVerifyUserRequest abdmRequest = new AbdmLoginVerifyUserRequest(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                request.getTxnId()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY_USER,
                abdmRequest,
                AbdmTokens.sessionAndTransaction(sessionToken, transactionToken),
                JsonNode.class
        );
    }
}
