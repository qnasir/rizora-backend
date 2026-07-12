package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.abdm.AbdmEnrolByDocumentRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.CreateEnrolmentNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmDocumentType;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmAuthByAbdmRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmConsent;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSessionTokenRequest;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import com.rizora.core.modules.abdm.shared.time.AbdmTimestampProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates our driving-licence enrolment requests into ABDM's. Responses go back to the caller
 * untouched.
 */
@Component
@RequiredArgsConstructor
public class AbdmDrivingLicenceEnrollmentGateway {

    private static final String GRANT_TYPE_CLIENT_CREDENTIALS = "client_credentials";

    /** No transaction exists yet on the first OTP, and this flow omits the field rather than send "". */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;
    private final AbdmTimestampProvider abdmTimestampProvider;

    /**
     * Mints a session token on ABDM's <em>old</em> gateway.
     * <p>
     * The driving-licence flow's session API sits on v0.5, unlike everything in the Aadhaar flow —
     * so this is a genuinely different call from {@code POST /api/v1/session/token}, not a duplicate.
     */
    public JsonNode generateSessionToken(SessionTokenRequest request) {

        AbdmSessionTokenRequest abdmRequest = new AbdmSessionTokenRequest(
                request.getClientId(),
                request.getClientSecret(),
                GRANT_TYPE_CLIENT_CREDENTIALS
        );

        return abdmClient.post(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.SESSION_TOKEN_V0_5,
                abdmRequest,
                JsonNode.class
        );
    }

    /**
     * Opens the enrolment with an OTP to the citizen's mobile.
     * <p>
     * This lands on the very same ABDM endpoint the Aadhaar flow's OTP does. The only thing marking
     * it as a driving-licence enrolment is {@code dl-flow} in the scope — drop that and ABDM reads
     * the identical request as an Aadhaar enrolment instead.
     */
    public JsonNode sendOtp(String sessionToken, SendOtpRequest request) {

        String encryptedMobile = abdmEncryptionService.encrypt(request.getMobile(), sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                dlEnrolmentScope(),
                IdentifierType.MOBILE.getLoginHint(),
                encryptedMobile,
                IdentifierType.MOBILE.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Answers the OTP, proving the citizen owns the mobile the enrolment was opened with.
     * <p>
     * Same ABDM endpoint the Aadhaar flow answers its mobile OTP on. The scope has to repeat exactly
     * what the OTP was requested under — {@code dl-flow} included — or ABDM cannot pair the two.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        String encryptedOtp = abdmEncryptionService.encrypt(request.getOtp(), sessionToken);

        AbdmAuthByAbdmRequest abdmRequest = new AbdmAuthByAbdmRequest(
                dlEnrolmentScope(),
                new AbdmAuthByAbdmRequest.AuthData(
                        List.of(AbdmAuthMethod.OTP),
                        new AbdmAuthByAbdmRequest.Otp(
                                abdmTimestampProvider.now(),
                                request.getTxnId(),
                                encryptedOtp
                        )
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_AUTH_BY_ABDM,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Sends the licence details and creates the enrolment number.
     * <p>
     * Nothing goes out encrypted here. That is not an oversight: unlike the Aadhaar flow, ABDM takes
     * the licence number and the citizen's details in plaintext on this endpoint, and encrypting them
     * would be rejected.
     */
    public JsonNode createEnrolmentNumber(String sessionToken, CreateEnrolmentNumberRequest request) {

        AbdmEnrolByDocumentRequest abdmRequest = new AbdmEnrolByDocumentRequest(
                request.getTxnId(),
                AbdmDocumentType.DRIVING_LICENCE,
                request.getDrivingLicenceNumber(),
                request.getFirstName(),
                request.getMiddleName(),
                request.getLastName(),
                request.getDob(),
                request.getGender(),
                request.getFrontSidePhoto(),
                request.getBackSidePhoto(),
                request.getAddress(),
                request.getState(),
                request.getDistrict(),
                request.getPinCode(),
                AbdmConsent.abhaEnrolment()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_DOCUMENT,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * The scope every call in this flow carries. Built in one place because ABDM matches the OTP
     * request against the OTP answer on it, so the two must agree exactly — and because {@code
     * dl-flow} is the only thing separating these calls from the Aadhaar flow's.
     */
    private List<String> dlEnrolmentScope() {
        return List.of(AbdmScope.ABHA_ENROL, AbdmScope.MOBILE_VERIFY, AbdmScope.DL_FLOW);
    }
}
