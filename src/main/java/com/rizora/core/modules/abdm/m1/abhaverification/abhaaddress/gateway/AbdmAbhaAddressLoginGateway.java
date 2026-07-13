package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.abdm.AbdmAbhaAddressSearchRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressVerifyRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates a verification-by-ABHA-address into ABDM's PHR calls. Responses go back untouched.
 * <p>
 * <strong>A different family of endpoints from everything above it.</strong> These live under
 * {@code /phr/web/login}, not {@code /profile}, and they take their own scope
 * ({@code abha-address-login}) and their own login hint ({@code abha-address}). None of it is
 * interchangeable with the ABHA-number flows: the same OTP, sent under the wrong scope, to the wrong
 * path, fails without saying which of the three was wrong.
 */
@Component
@RequiredArgsConstructor
public class AbdmAbhaAddressLoginGateway {

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Asks which ways this ABHA address can be proved — which depends on what the citizen has linked to
     * it.
     * <p>
     * <strong>The address is plaintext on this call and encrypted on the next.</strong> Both are correct,
     * and the difference is worth knowing rather than tidying away: this asks <em>how</em> the address
     * could be proved, which is not a secret; the next call begins proving it, which is.
     */
    public JsonNode searchAuthMethods(String sessionToken, AbhaAddressRequest request) {

        AbdmAbhaAddressSearchRequest abdmRequest =
                new AbdmAbhaAddressSearchRequest(request.getAbhaAddress());

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PHR_SEARCH_AUTH_METHODS,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Opens the verification: an OTP against the ABHA address.
     * <p>
     * The body is the same five fields every request-OTP in this codebase sends — and every one of them
     * differs from the profile flows': a different path, a different scope, a different hint. Only the
     * <em>shape</em> is shared, which is why the record is.
     */
    public JsonNode sendOtp(String sessionToken, AbhaAddressSendOtpRequest request) {

        AbhaAddressAuthMethod method = request.getAuthMethod();

        String encryptedAbhaAddress =
                abdmEncryptionService.encrypt(request.getAbhaAddress(), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                method.scope(),
                AbdmLoginHint.ABHA_ADDRESS,
                encryptedAbhaAddress,
                method.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PHR_REQUEST_OTP,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Answers the OTP and gets the citizen's token back.
     * <p>
     * The scope is read from the same {@link AbhaAddressAuthMethod} that sent the OTP, so the two halves
     * cannot disagree. (The find-ABHA flow is the one place where they deliberately do; here they must
     * match.)
     * <p>
     * Note the endpoint: {@code /phr/web/login/abha/verify}, not the profile flows'
     * {@code /profile/login/verify}. The bodies are identical in shape, which is exactly what makes
     * posting one to the other's path an easy mistake.
     */
    public JsonNode verify(String sessionToken, AbhaAddressVerifyRequest request) {

        AbhaAddressAuthMethod method = request.getAuthMethod();
        List<String> scope = method.scope();
        String txnId = request.getTxnId();

        AbdmLoginVerifyRequest abdmRequest = switch (method) {
            case MOBILE_OTP, AADHAAR_OTP -> AbdmLoginVerifyRequest.byOtp(
                    scope,
                    new AbdmLoginVerifyRequest.Otp(
                            txnId,
                            abdmEncryptionService.encrypt(request.getOtp(), sessionToken)
                    )
            );
            // The PID blocks are the device's own signed captures. Nothing here is encrypted by us, and
            // each biometric gets ABDM's own key for it — fingerPrintAuthPid, faceAuthPid — which are
            // not derivable from one another.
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
                AbdmEndpoints.Abha.PHR_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /** Reads the health record behind the ABHA address. Needs the citizen's token as well as ours. */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PHR_PROFILE,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Downloads the PHR card — an image, so the bytes are taken as bytes and never decoded to text.
     * <p>
     * ABDM's own sample sends this one with <em>no</em> session token, only the citizen's. We send both,
     * because an extra valid {@code Authorization} header is far likelier to be ignored than a missing
     * required one is to be forgiven — but it is the one thing in this module worth confirming on
     * sandbox, and if ABDM objects the fix is to build the tokens without a session here.
     */
    public AbdmBinaryResponse downloadCard(String sessionToken, String abhaToken) {

        return abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PHR_CARD,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
        );
    }

    /**
     * Downloads the PHR QR code — an image, so the bytes are taken as bytes.
     * <p>
     * A different endpoint from the ABHA account's QR code, and a different picture. Relayed under
     * whatever content type ABDM answered with, so if it turns out not to be an image at all, the caller
     * still gets exactly what ABDM sent.
     */
    public AbdmBinaryResponse downloadQrCode(String sessionToken, String abhaToken) {

        return abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PHR_QR_CODE,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
        );
    }
}
