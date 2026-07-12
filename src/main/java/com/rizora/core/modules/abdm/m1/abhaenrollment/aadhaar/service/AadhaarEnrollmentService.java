package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.CreateAbhaRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SetAbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.VerifyMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway.AbdmAadhaarEnrollmentGateway;
import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AadhaarEnrollmentService {

    private final AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    public JsonNode sendOtp(String sessionToken, SendOtpRequest request) {

        validateIdentifier(request);

        return abdmAadhaarEnrollmentGateway.sendOtp(sessionToken, request);
    }

    /**
     * Sends an OTP to a mobile number so the citizen can prove they own it. Every field's shape is
     * already settled by the annotations on {@link SendMobileOtpRequest}.
     */
    public JsonNode sendMobileOtp(String sessionToken, SendMobileOtpRequest request) {

        return abdmAadhaarEnrollmentGateway.sendMobileOtp(sessionToken, request);
    }

    /**
     * Answers the mobile OTP. Every field's shape is already settled by the annotations on
     * {@link VerifyMobileOtpRequest}.
     */
    public JsonNode verifyMobileOtp(String sessionToken, VerifyMobileOtpRequest request) {

        return abdmAadhaarEnrollmentGateway.verifyMobileOtp(sessionToken, request);
    }

    /**
     * Asks ABDM to email the citizen a verification link. Needs the citizen's own ABHA token as well
     * as ours — it touches their profile, not an enrolment in progress.
     */
    public JsonNode sendEmailVerificationLink(
            String sessionToken,
            String abhaToken,
            SendEmailVerificationLinkRequest request
    ) {

        return abdmAadhaarEnrollmentGateway.sendEmailVerificationLink(sessionToken, abhaToken, request);
    }

    /**
     * Answers the OTP challenge and creates the ABHA. The shape of every field is already settled by
     * the annotations on {@link CreateAbhaRequest}, so there is nothing to check here beyond them.
     */
    public JsonNode createAbha(String sessionToken, CreateAbhaRequest request) {

        return abdmAadhaarEnrollmentGateway.createAbha(sessionToken, request);
    }

    /**
     * Reads the citizen's ABHA profile. Needs their own token as well as ours — it returns their
     * health details, not ours.
     */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmAadhaarEnrollmentGateway.getProfile(sessionToken, abhaToken);
    }

    /** Downloads the citizen's ABHA card — an image, not JSON. */
    public AbdmBinaryResponse downloadAbhaCard(String sessionToken, String abhaToken) {

        return abdmAadhaarEnrollmentGateway.downloadAbhaCard(sessionToken, abhaToken);
    }

    /**
     * Claims the ABHA address the citizen chose. Every field's shape is already settled by the
     * annotations on {@link SetAbhaAddressRequest}.
     */
    public JsonNode setAbhaAddress(String sessionToken, SetAbhaAddressRequest request) {

        return abdmAadhaarEnrollmentGateway.setAbhaAddress(sessionToken, request);
    }

    /**
     * Lists the ABHA addresses the citizen could claim.
     * <p>
     * The txnId arrives as a query parameter rather than in a body, so a caller who sends
     * {@code ?txnId=} gets an empty string past the framework's required-parameter check —
     * hence the explicit test for content.
     */
    public JsonNode suggestAbhaAddresses(String sessionToken, String txnId) {

        if (!StringUtils.hasText(txnId)) {
            throw new InvalidRequestException(
                    "txnId",
                    "txnId is required — use the one from the enrolment already in progress"
            );
        }

        return abdmAadhaarEnrollmentGateway.suggestAbhaAddresses(sessionToken, txnId);
    }

    private void validateIdentifier(SendOtpRequest request) {

        IdentifierType identifierType = request.getIdentifierType();

        // MOBILE is a valid identifier to ABDM, but not for *this* step: it would go out with a
        // mobile loginHint under an abha-enrol scope, which ABDM rejects. Point the caller at the
        // endpoint that pairs them correctly rather than letting the combination be built at all.
        if (identifierType != IdentifierType.AADHAAR) {
            throw new InvalidRequestException(
                    "identifierType",
                    "this endpoint opens an enrolment by Aadhaar, so identifierType must be AADHAAR."
                            + " To send an OTP to a mobile number during an enrolment already in"
                            + " progress, call POST /api/v1/abha/enrollment/aadhaar/mobile/otp"
            );
        }

        // A malformed Aadhaar number is worth catching here: once encrypted, ABDM's rejection says
        // nothing useful about which field was wrong.
        if (!identifierType.matches(request.getIdentifierValue())) {
            throw new InvalidRequestException(
                    "identifierValue",
                    "identifierValue must be " + identifierType.getExpected()
                            + " when identifierType is " + identifierType.name()
            );
        }
    }
}
