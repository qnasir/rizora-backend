package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.dto.request.FaceLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.dto.request.FingerprintLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris.dto.request.IrisLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Translates a verification-by-ABHA-number into ABDM's calls. Responses go back untouched.
 * <p>
 * One gateway for every way of proving the number, because ABDM has one pair of endpoints for all of
 * them. What differs between the methods is carried by {@link AbhaNumberLoginMethod} and nothing else —
 * so a new method is an enum constant and a controller, not another copy of this.
 */
@Component
@RequiredArgsConstructor
public class AbdmAbhaNumberLoginGateway {

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Opens the verification, whatever the citizen will prove themselves with.
     * <p>
     * ABDM's endpoint is called {@code request/otp}, and for the face method no OTP is sent to anyone —
     * the call only opens a transaction and hands back a {@code txnId} for the capture to quote. Named
     * for what it does rather than for what ABDM called it, because a method named {@code sendOtp} that
     * sends no OTP is a lie the next person has to discover.
     * <p>
     * The login hint is fixed — every method here identifies the citizen by their ABHA number. The OTP
     * system is not, and that is the whole reason the two are separate fields: the same
     * {@code abha-number} hint pairs with UIDAI on one method and with ABDM's own sender on the next.
     */
    public JsonNode requestLogin(
            String sessionToken,
            AbhaNumberLoginMethod method,
            AbhaNumberRequest request
    ) {

        String encryptedAbhaNumber = abdmEncryptionService.encrypt(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                sessionToken
        );

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                method.getScope(),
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
     * Closes the verification: answers the OTP and, if it is right, gets the citizen's ABHA token back.
     * <p>
     * The scope is read from the same {@link AbhaNumberLoginMethod} that sent the OTP, so the two halves
     * cannot disagree. Note the endpoint is {@code profile/login/verify} — not the enrolment's
     * {@code enrollment/auth/byAbdm}, whose body is similar but carries a timestamp this one does not.
     */
    public JsonNode verifyOtp(
            String sessionToken,
            AbhaNumberLoginMethod method,
            VerifyOtpRequest request
    ) {

        String encryptedOtp = abdmEncryptionService.encrypt(request.getOtp(), sessionToken);

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byOtp(
                method.getScope(),
                new AbdmLoginVerifyRequest.Otp(request.getTxnId(), encryptedOtp)
        );

        return verify(sessionToken, abdmRequest);
    }

    /**
     * Closes the verification with a face capture.
     * <p>
     * <strong>Nothing here is encrypted.</strong> That is not an oversight: the PID block arrives from
     * the device already encrypted and signed under UIDAI's rules, and encrypting it again destroys it.
     * ABDM's rejection will not tell you that is what happened. The transaction identifies the citizen,
     * so there is no Aadhaar number to encrypt either.
     * <p>
     * The PID field is {@code faceAuthPid} here and {@code rdPidData} on the enrolment's face call — the
     * same capture under two names. The record enforces the right one.
     */
    public JsonNode verifyFace(
            String sessionToken,
            AbhaNumberLoginMethod method,
            FaceLoginRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byFace(
                method.getScope(),
                new AbdmLoginVerifyRequest.Face(request.getTxnId(), request.getFaceAuthPid())
        );

        return verify(sessionToken, abdmRequest);
    }

    /**
     * Closes the verification with a fingerprint.
     * <p>
     * Same rules as the face: <strong>nothing is encrypted</strong>. The PID block arrives already
     * encrypted and signed by the device, and encrypting it again destroys it — a failure ABDM's
     * rejection will not describe.
     * <p>
     * The PID field here is {@code fingerPrintAuthPid}, which is also what the enrolment's fingerprint
     * call uses. That the two agree is a coincidence of ABDM's naming, not a rule — the face's do not.
     */
    public JsonNode verifyFingerprint(
            String sessionToken,
            AbhaNumberLoginMethod method,
            FingerprintLoginRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byFingerprint(
                method.getScope(),
                new AbdmLoginVerifyRequest.Bio(request.getTxnId(), request.getFingerPrintAuthPid())
        );

        return verify(sessionToken, abdmRequest);
    }

    /**
     * Closes the verification with an iris scan.
     * <p>
     * Same rules as the other two biometrics: <strong>nothing is encrypted</strong>. The PID block is the
     * device's own signed capture and is relayed exactly as received.
     * <p>
     * The PID field is {@code irisAuthPid} — plain camelCase, unlike the enrolment's iris call, which
     * takes the same capture as {@code "Pid"} with a capital P. The two have nothing in common but the
     * bytes.
     */
    public JsonNode verifyIris(
            String sessionToken,
            AbhaNumberLoginMethod method,
            IrisLoginRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byIris(
                method.getScope(),
                new AbdmLoginVerifyRequest.Iris(request.getTxnId(), request.getIrisAuthPid())
        );

        return verify(sessionToken, abdmRequest);
    }

    /** Every method closes on the same endpoint; only the auth block differs. */
    private JsonNode verify(String sessionToken, AbdmLoginVerifyRequest abdmRequest) {

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
