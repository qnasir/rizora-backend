package com.rizora.core.modules.abdm.m1.profilemanagement.contact.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request.UpdateEmailRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request.UpdateMobileRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.contact.service.ProfileContactService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Changing the email address or mobile number on a citizen's ABHA.
 * <p>
 * Two calls each, and the same two calls in both cases: ABDM sends an OTP <strong>to the contact being
 * added</strong>, and the citizen answers it. That is the whole mechanism — a number or an address the
 * citizen cannot receive a code at cannot be attached to their ABHA.
 * <p>
 * <strong>Both need the citizen's token as well as yours.</strong> That is what makes these profile edits
 * rather than logins: the citizen must already have proved who they are, by enrolling or by verifying,
 * before they can change what is on their record.
 * <pre>
 * X-ABDM-Session-Token: eyJ...   ← yours
 * X-ABHA-Token:         eyJ...   ← the citizen's
 * </pre>
 * <p>
 * Do not confuse the email flow here with ABDM's email <em>link</em> mechanism
 * ({@code /api/v1/abha/enrollment/aadhaar/email/verification-link}), which mails the citizen a link
 * instead of a code. Different scope, different endpoint, different thing in their inbox.
 */
@RestController
@RequestMapping("/api/v1/abha/profile")
@RequiredArgsConstructor
public class ProfileContactController {

    private final ProfileContactService profileContactService;

    /**
     * Sends an OTP to the email address being added.
     * <p>
     * ABDM's response carries a {@code txnId}. Hold on to it — we store nothing.
     */
    @PostMapping("/email/otp")
    public ApiResponse<JsonNode> sendEmailOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody UpdateEmailRequest request
    ) {

        return ApiResponse.success(
                profileContactService.sendEmailOtp(sessionToken, abhaToken, request));
    }

    /** Answers the OTP. The email is now on the citizen's ABHA. */
    @PostMapping("/email/verify")
    public ApiResponse<JsonNode> verifyEmailOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(
                profileContactService.verifyEmailOtp(sessionToken, abhaToken, request));
    }

    /**
     * Sends an OTP to the mobile number being added.
     * <p>
     * ABDM's own sender delivers it — not UIDAI's. The number does not need to be the one on the citizen's
     * Aadhaar, and that is the point: this is how a citizen moves their ABHA to a phone they still have.
     */
    @PostMapping("/mobile/otp")
    public ApiResponse<JsonNode> sendMobileOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody UpdateMobileRequest request
    ) {

        return ApiResponse.success(
                profileContactService.sendMobileOtp(sessionToken, abhaToken, request));
    }

    /** Answers the OTP. The mobile is now on the citizen's ABHA. */
    @PostMapping("/mobile/verify")
    public ApiResponse<JsonNode> verifyMobileOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(
                profileContactService.verifyMobileOtp(sessionToken, abhaToken, request));
    }
}
