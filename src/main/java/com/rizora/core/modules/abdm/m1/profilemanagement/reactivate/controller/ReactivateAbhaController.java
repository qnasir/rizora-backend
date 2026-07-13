package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateVerifyRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.service.ReactivateAbhaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Switching a deactivated ABHA back on.
 * <p>
 * <strong>Send no citizen token. There cannot be one.</strong>
 * <p>
 * That is the one thing to take from this page, and it is the opposite of what the neighbouring endpoints
 * teach. Deactivating an ABHA needs the citizen's {@code X-ABHA-Token}; reactivating it cannot use one,
 * because a citizen whose account is switched off holds no valid token for it. <strong>A reactivation is a
 * login</strong> — and like any login, the verify step <em>answers</em> with the token, rather than asking
 * for it.
 * <p>
 * On the wire that shows up everywhere: these calls go to ABDM's {@code /profile/login/...} endpoints, not
 * the {@code /profile/account/...} ones the rest of this section uses, and their scope is rooted in
 * {@code abha-login} rather than {@code abha-profile}.
 * <p>
 * Three routes, and all of them end with the citizen holding a token again:
 * <ul>
 *   <li><strong>Aadhaar OTP</strong> — {@code /otp} with {@code otpChannel: AADHAAR}, then {@code /verify}</li>
 *   <li><strong>ABHA OTP</strong> — {@code /otp} with {@code otpChannel: ABDM}, then {@code /verify}</li>
 *   <li><strong>Password</strong> — {@code /password}. One call.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/abha/profile/reactivate")
@RequiredArgsConstructor
public class ReactivateAbhaController {

    private final ReactivateAbhaService reactivateAbhaService;

    /**
     * Sends the OTP. Nothing is reactivated by this call.
     * <p>
     * {@code otpChannel} decides which phone rings — {@code AADHAAR} reaches the mobile behind the citizen's
     * Aadhaar, {@code ABDM} the one registered against their ABHA. <strong>Send the same value to
     * {@code /verify}</strong>: it decides the scope as well as the sender, and ABDM matches the two halves
     * of the transaction on the scope.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody ReactivateOtpRequest request
    ) {

        return ApiResponse.success(reactivateAbhaService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP. The ABHA is switched back on.
     * <p>
     * <strong>ABDM's response carries the citizen's token</strong> — the one they could not have held while
     * their account was off. That is the value {@code X-ABHA-Token} wants on every profile call from here
     * on.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody ReactivateVerifyRequest request
    ) {

        return ApiResponse.success(reactivateAbhaService.verifyOtp(sessionToken, request));
    }

    /**
     * Switches the ABHA back on with the citizen's password. One call, and the response carries their token.
     * <p>
     * Note that the ABHA number goes to ABDM in <strong>plaintext</strong> on this route, where the OTP
     * route encrypts the identical number. Both are ABDM's; we copy each as they have it.
     */
    @PostMapping("/password")
    public ApiResponse<JsonNode> reactivateWithPassword(
            @SessionToken String sessionToken,
            @Valid @RequestBody ReactivateByPasswordRequest request
    ) {

        return ApiResponse.success(
                reactivateAbhaService.reactivateWithPassword(sessionToken, request));
    }
}
