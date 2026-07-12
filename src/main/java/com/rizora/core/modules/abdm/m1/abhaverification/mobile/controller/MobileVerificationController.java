package com.rizora.core.modules.abdm.m1.abhaverification.mobile.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.http.TransactionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.MobileSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.SelectAbhaRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.service.MobileVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their mobile number.
 * <p>
 * <strong>Three calls, not two</strong>, and the third is not optional. A mobile number is not a unique
 * identifier — one number can be registered against several ABHAs — so answering the OTP proves the
 * citizen holds the phone without saying which account they meant. The verify step therefore returns a
 * <em>list</em> of ABHAs and a transaction token; the third call names one and gets that citizen's token.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/mobile")
@RequiredArgsConstructor
public class MobileVerificationController {

    private final MobileVerificationService mobileVerificationService;

    /**
     * Sends the OTP, from ABDM's own sender, to the number given.
     * <p>
     * ABDM's response carries a {@code txnId}. Both the calls after this one quote it back, and we store
     * nothing, so if it is lost the verification has to start again.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody MobileSendOtpRequest request
    ) {

        return ApiResponse.success(mobileVerificationService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP, and lists the ABHAs registered against the number.
     * <p>
     * <strong>The {@code token} in this response is not the citizen's ABHA token.</strong> It looks
     * exactly like one — same field name, same JWT shape — and in every ABHA-number flow that field
     * <em>is</em> the real thing. Here it is a transaction token: the OTP is answered, but no ABHA has
     * been chosen yet, so there is no citizen to have a token. Send it back on {@code /select-abha} in
     * the {@code X-ABDM-Transaction-Token} header. Sending it as {@code X-ABHA-Token} anywhere else will
     * fail in a way that does not mention the mix-up.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(mobileVerificationService.verifyOtp(sessionToken, request));
    }

    /**
     * Names which of the ABHAs on that number the citizen meant, and completes the verification.
     * <p>
     * ABDM calls this "Verify User". It is the only call in Rizora that takes the transaction token, and
     * it is the one that finally answers with the <strong>citizen's</strong> ABHA token — the value
     * {@code X-ABHA-Token} wants on a profile call — plus a refresh token.
     * <p>
     * Required even when the number has exactly one ABHA against it: ABDM has no shortcut for that case,
     * and the citizen's token does not exist until an account is named.
     */
    @PostMapping("/select-abha")
    public ApiResponse<JsonNode> selectAbha(
            @SessionToken String sessionToken,
            @TransactionToken String transactionToken,
            @Valid @RequestBody SelectAbhaRequest request
    ) {

        return ApiResponse.success(
                mobileVerificationService.selectAbha(sessionToken, transactionToken, request)
        );
    }
}
