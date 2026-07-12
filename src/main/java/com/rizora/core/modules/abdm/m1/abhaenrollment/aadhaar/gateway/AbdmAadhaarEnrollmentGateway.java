package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm.AbdmAbhaAddressRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmAuthByAbdmRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm.AbdmEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.CreateAbhaRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SetAbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.VerifyMobileOtpRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmConsent;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import com.rizora.core.modules.abdm.shared.time.AbdmTimestampProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Translates our enrolment requests into ABDM's. Responses come back as a raw {@link JsonNode}
 * and are handed to the caller untouched — ABDM's enrolment payloads carry a lot of fields we have
 * no reason to model, and typing them would mean a code change every time ABDM adds one.
 */
@Component
@RequiredArgsConstructor
public class AbdmAadhaarEnrollmentGateway {

    /** ABDM rejects a null txnId; a first OTP request must send an empty string. */
    private static final String NO_TRANSACTION = "";

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;
    private final AbdmTimestampProvider abdmTimestampProvider;

    /** Opens the enrolment: an OTP to the citizen's Aadhaar-linked mobile, sent by UIDAI. */
    public JsonNode sendOtp(String sessionToken, SendOtpRequest request) {

        return requestOtp(
                sessionToken,
                request.getTxnId() == null ? NO_TRANSACTION : request.getTxnId(),
                List.of(AbdmScope.ABHA_ENROL),
                request.getIdentifierType(),
                request.getIdentifierValue()
        );
    }

    /**
     * An OTP to a mobile number the citizen wants on their ABHA, so they can prove they own it.
     * Same ABDM endpoint as {@link #sendOtp}, but the scope carries {@code mobile-verify} and the
     * OTP comes from ABDM's own sender rather than UIDAI.
     */
    public JsonNode sendMobileOtp(String sessionToken, SendMobileOtpRequest request) {

        return requestOtp(
                sessionToken,
                request.getTxnId(),
                List.of(AbdmScope.ABHA_ENROL, AbdmScope.MOBILE_VERIFY),
                IdentifierType.MOBILE,
                request.getMobile()
        );
    }

    /**
     * Answers the mobile OTP, proving the citizen owns the number. Note this goes to a different
     * ABDM endpoint from {@link #createAbha} — {@code auth/byAbdm} rather than {@code enrol/byAadhaar}
     * — and carries the same scope the OTP was requested under, so ABDM can match the two.
     */
    public JsonNode verifyMobileOtp(String sessionToken, VerifyMobileOtpRequest request) {

        String encryptedOtp = abdmEncryptionService.encrypt(request.getOtp(), sessionToken);

        AbdmAuthByAbdmRequest abdmRequest = new AbdmAuthByAbdmRequest(
                List.of(AbdmScope.ABHA_ENROL, AbdmScope.MOBILE_VERIFY),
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
     * Asks ABDM to email the citizen a verification link.
     * <p>
     * The first call here that needs <em>both</em> tokens: the session token says which integrator is
     * asking, and the ABHA token says whose profile is being touched. ABDM rejects it without the
     * second one, since an email belongs to a citizen, not to us.
     */
    public JsonNode sendEmailVerificationLink(
            String sessionToken,
            String abhaToken,
            SendEmailVerificationLinkRequest request
    ) {

        String encryptedEmail = abdmEncryptionService.encrypt(request.getEmail(), sessionToken);

        AbdmEmailVerificationLinkRequest abdmRequest = new AbdmEmailVerificationLinkRequest(
                List.of(AbdmScope.ABHA_PROFILE, AbdmScope.EMAIL_LINK_VERIFY),
                IdentifierType.EMAIL.getLoginHint(),
                encryptedEmail,
                IdentifierType.EMAIL.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_EMAIL_VERIFICATION_LINK,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Asks ABDM for the ABHA addresses the citizen could claim.
     * <p>
     * A GET with no body, so the transaction travels in a header — {@code Transaction_Id}, ABDM's
     * spelling — rather than in the JSON, as it does everywhere else in this flow.
     */
    public JsonNode suggestAbhaAddresses(String sessionToken, String txnId) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ADDRESS_SUGGESTION,
                AbdmTokens.session(sessionToken),
                Map.of(AbdmHeaders.ABDM_TRANSACTION_ID, txnId),
                JsonNode.class
        );
    }

    /**
     * Reads the citizen's ABHA profile.
     * <p>
     * Needs both tokens, like the email link does: it returns someone's own health details, so ABDM
     * wants the citizen's token saying whose, not just ours saying who is asking.
     */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Downloads the citizen's ABHA card.
     * <p>
     * The one ABDM call in this flow that does not answer in JSON — it returns the image itself, so
     * the bytes are taken as bytes and never decoded to text.
     */
    public AbdmBinaryResponse downloadAbhaCard(String sessionToken, String abhaToken) {

        return abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ABHA_CARD,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
        );
    }

    /** Claims the ABHA address the citizen chose. Nothing here is sensitive, so nothing is encrypted. */
    public JsonNode setAbhaAddress(String sessionToken, SetAbhaAddressRequest request) {

        AbdmAbhaAddressRequest abdmRequest = AbdmAbhaAddressRequest.of(
                request.getTxnId(),
                request.getAbhaAddress(),
                request.isPreferred()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ABHA_ADDRESS,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * ABDM serves every OTP in the enrolment from one endpoint; only the scope and the identifier
     * tell the flows apart. Building the body in one place keeps the loginHint and otpSystem
     * paired correctly no matter which step is asking.
     */
    private JsonNode requestOtp(
            String sessionToken,
            String txnId,
            List<String> scope,
            IdentifierType identifierType,
            String identifierValue
    ) {

        String encryptedIdentifier = abdmEncryptionService.encrypt(identifierValue, sessionToken);

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                txnId,
                scope,
                identifierType.getLoginHint(),
                encryptedIdentifier,
                identifierType.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    public JsonNode createAbha(String sessionToken, CreateAbhaRequest request) {

        String encryptedOtp = abdmEncryptionService.encrypt(request.getOtp(), sessionToken);

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byOtp(
                new AbdmEnrolByAadhaarRequest.Otp(
                        request.getTxnId(),
                        encryptedOtp,
                        request.getMobile()
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
