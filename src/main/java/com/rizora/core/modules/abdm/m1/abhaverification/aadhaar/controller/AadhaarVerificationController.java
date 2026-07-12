package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.dto.request.AadhaarSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.service.AadhaarVerificationService;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their Aadhaar number.
 * <p>
 * Two calls, not three. Unlike a mobile number, an Aadhaar identifies exactly one ABHA, so there is
 * nothing to choose between: the verify step answers with the citizen's token directly, and no
 * transaction token appears anywhere in this flow.
 * <p>
 * Do not confuse this with <em>enrolment</em> by Aadhaar, which creates an ABHA. This verifies one that
 * already exists. The bodies are similar and the endpoints are not.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/aadhaar")
@RequiredArgsConstructor
public class AadhaarVerificationController {

    private final AadhaarVerificationService aadhaarVerificationService;

    /**
     * Sends the OTP.
     * <p>
     * UIDAI sends it, so it lands on the mobile they have on file against this Aadhaar. If the citizen
     * no longer holds that number, this flow cannot complete — verify them by ABHA number instead.
     * <p>
     * ABDM's response carries a {@code txnId}. Hold on to it; we store nothing.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody AadhaarSendOtpRequest request
    ) {

        return ApiResponse.success(aadhaarVerificationService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP and completes the verification.
     * <p>
     * ABDM's response carries a {@code token} — and here it really is the <strong>citizen's ABHA
     * token</strong>, the value {@code X-ABHA-Token} wants on a profile call. (In the mobile flow the
     * same field at the same step is not: see {@code /api/v1/abha/verification/mobile/verify}.)
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(aadhaarVerificationService.verifyOtp(sessionToken, request));
    }
}
