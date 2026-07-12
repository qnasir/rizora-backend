package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.aadhaarotp.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.aadhaarotp.service.AbhaNumberAadhaarOtpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their ABHA number, with an OTP from UIDAI.
 * <p>
 * The OTP goes to the mobile linked to the <em>Aadhaar</em> behind the ABHA — not necessarily the
 * number the citizen uses with their ABHA, and not necessarily one the hospital knows. Worth saying
 * out loud, because it is the difference between this flow and the mobile-OTP one beside it.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-number/aadhaar-otp")
@RequiredArgsConstructor
public class AbhaNumberAadhaarOtpController {

    private final AbhaNumberAadhaarOtpService abhaNumberAadhaarOtpService;

    /**
     * Sends the OTP.
     * <p>
     * ABDM's response carries a {@code txnId}. Hold on to it — the verify step quotes it back, and we
     * store nothing, so if it is lost the verification has to start again.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaNumberRequest request
    ) {

        return ApiResponse.success(abhaNumberAadhaarOtpService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP and completes the verification.
     * <p>
     * ABDM's response carries a {@code token} — the citizen's own ABHA token, and the point of the
     * whole flow. It is what a profile call wants in {@code X-ABHA-Token}; it is not the session token
     * and does not replace it. We store nothing, so it belongs to the caller from here on.
     * <p>
     * The scope is not a parameter: it must match the one the OTP was sent under, so this endpoint
     * supplies it rather than trusting a caller to repeat it.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(abhaNumberAadhaarOtpService.verifyOtp(sessionToken, request));
    }
}
