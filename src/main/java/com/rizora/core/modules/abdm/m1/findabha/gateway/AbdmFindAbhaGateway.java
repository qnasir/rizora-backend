package com.rizora.core.modules.abdm.m1.findabha.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import com.rizora.core.modules.abdm.m1.findabha.dto.abdm.AbdmAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaChallengeRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaVerifyRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates a find-ABHA into ABDM's calls. Responses go back to the caller untouched.
 * <p>
 * Three calls, and the middle one is unlike any other {@code request/otp} in this codebase:
 * <ul>
 *   <li>it <strong>sends a txnId</strong> — the search already opened the transaction, so this quotes
 *       it back rather than opening one;</li>
 *   <li>its {@code loginId} is <strong>an index, not an identifier</strong> — which of the ABHAs the
 *       search returned;</li>
 *   <li>its scope carries {@code search-abha}, which the verify then <strong>drops</strong>. See
 *       {@link FindAbhaAuthMethod}.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class AbdmFindAbhaGateway {

    /** Nothing is being proved yet, so nothing narrows the scope. */
    private static final List<String> SEARCH_SCOPE = List.of(AbdmScope.SEARCH_ABHA);

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Finds the ABHAs registered against a mobile number.
     * <p>
     * Answers with a <em>list</em>, and each entry carries its own {@code txnId}. A mobile number can
     * belong to several ABHAs, which is the whole reason the next call names one by index.
     */
    public JsonNode search(String sessionToken, FindAbhaSearchRequest request) {

        String encryptedMobile = abdmEncryptionService.encrypt(request.getMobile(), sessionToken);

        AbdmAbhaSearchRequest abdmRequest = new AbdmAbhaSearchRequest(SEARCH_SCOPE, encryptedMobile);

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ABHA_SEARCH,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Opens the challenge on the ABHA the caller chose.
     * <p>
     * The {@code loginId} here is the <strong>index</strong> — the position of the chosen account in the
     * search results — RSA-encrypted like any other loginId. There is nothing secret about the number 0;
     * ABDM requires the encryption anyway, and a plaintext index is rejected.
     * <p>
     * Unlike every other request-OTP in this codebase, this one carries the transaction the search
     * opened. Omitting it would leave ABDM with no list to index into.
     */
    public JsonNode requestChallenge(String sessionToken, FindAbhaChallengeRequest request) {

        FindAbhaAuthMethod method = request.getAuthMethod();

        String encryptedIndex = abdmEncryptionService.encrypt(request.getIndex(), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                request.getTxnId(),
                method.requestScope(),
                AbdmLoginHint.INDEX,
                encryptedIndex,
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
     * Answers the challenge, and gets the citizen's ABHA token back.
     * <p>
     * <strong>The scope here is not the scope the challenge was opened with</strong> — {@code search-abha}
     * is dropped. That is ABDM's design, not an oversight of ours, and it is why this flow does not reuse
     * the verification module's login enum. See {@link FindAbhaAuthMethod}.
     * <p>
     * The auth block is chosen from the method, so the PID a caller sends cannot land under the wrong
     * key: ABDM names it {@code fingerPrintAuthPid}, {@code faceAuthPid} or {@code irisAuthPid} depending
     * on the device, and none of those is derivable from the others.
     */
    public JsonNode verify(String sessionToken, FindAbhaVerifyRequest request) {

        FindAbhaAuthMethod method = request.getAuthMethod();
        List<String> scope = method.verifyScope();
        String txnId = request.getTxnId();

        AbdmLoginVerifyRequest abdmRequest = switch (method) {
            case MOBILE_OTP, AADHAAR_OTP -> AbdmLoginVerifyRequest.byOtp(
                    scope,
                    new AbdmLoginVerifyRequest.Otp(
                            txnId,
                            abdmEncryptionService.encrypt(request.getOtp(), sessionToken)
                    )
            );
            // The PID blocks are the device's own signed captures. Nothing here is encrypted by us.
            case FINGERPRINT -> AbdmLoginVerifyRequest.byFingerprint(
                    scope,
                    new AbdmLoginVerifyRequest.Bio(txnId, request.getPid())
            );
            case FACE -> AbdmLoginVerifyRequest.byFace(
                    scope,
                    new AbdmLoginVerifyRequest.Face(txnId, request.getPid())
            );
            case IRIS -> AbdmLoginVerifyRequest.byIris(
                    scope,
                    new AbdmLoginVerifyRequest.Iris(txnId, request.getPid())
            );
        };

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
