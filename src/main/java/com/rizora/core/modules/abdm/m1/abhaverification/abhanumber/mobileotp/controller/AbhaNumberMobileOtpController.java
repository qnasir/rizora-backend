package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.mobileotp.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.mobileotp.service.AbhaNumberMobileOtpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their ABHA number, with an OTP sent by ABDM.
 * <p>
 * The request body is identical to the Aadhaar-OTP endpoint's, and so is the ABHA number you send. The
 * difference is <strong>where the OTP lands</strong>: here it goes to the mobile registered against the
 * ABHA, and there it goes to the mobile linked to the Aadhaar behind it. Those are often the same
 * number and sometimes not, which is exactly why both endpoints exist.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-number/mobile-otp")
@RequiredArgsConstructor
public class AbhaNumberMobileOtpController {

    private final AbhaNumberMobileOtpService abhaNumberMobileOtpService;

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

        return ApiResponse.success(abhaNumberMobileOtpService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP and completes the verification.
     * <p>
     * Identical in every respect to the Aadhaar-OTP endpoint's verify — same body, same response — which
     * is the point: the citizen proved themselves with a different phone, and nothing downstream of that
     * needs to care.
     * <p>
     * ABDM's response carries a {@code token}: the citizen's own ABHA token, what {@code X-ABHA-Token}
     * wants on a profile call. It is not a session token and does not replace yours. We store nothing,
     * so it is the caller's to hold from here.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(abhaNumberMobileOtpService.verifyOtp(sessionToken, request));
    }
}
