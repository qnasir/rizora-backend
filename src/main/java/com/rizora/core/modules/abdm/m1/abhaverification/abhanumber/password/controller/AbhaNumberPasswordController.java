package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.dto.request.VerifyPasswordRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.service.AbhaNumberPasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by the password on their ABHA.
 * <p>
 * The odd flow of the three. There is no OTP, so nothing is sent to the citizen, so there is
 * <strong>no {@code txnId} anywhere</strong> — the search does not open a transaction, and the verify
 * does not quote one. The two calls are independent; the verify works whether or not you searched first.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-number/password")
@RequiredArgsConstructor
public class AbhaNumberPasswordController {

    private final AbhaNumberPasswordService abhaNumberPasswordService;

    /**
     * Looks up the ABHA before asking for the password — so a hospital can confirm the number exists,
     * and show the citizen whose account they are about to log into.
     * <p>
     * The ABHA number is <em>not</em> encrypted on this call. It is the only one in the ABHA-number
     * flows where that is true, and the only one where a badly formatted number comes back as a bad
     * number rather than as a citizen who does not exist.
     */
    @PostMapping("/search")
    public ApiResponse<JsonNode> search(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaNumberRequest request
    ) {

        return ApiResponse.success(abhaNumberPasswordService.search(sessionToken, request));
    }

    /**
     * Verifies the password and completes the verification.
     * <p>
     * Send both values in plaintext. We encrypt the <strong>password</strong> and pass the ABHA number
     * through as it is — ABDM identifies the account from that number, so it cannot be encrypted.
     * <p>
     * ABDM's response carries a {@code token}: the citizen's own ABHA token, what {@code X-ABHA-Token}
     * wants on a profile call. It is not a session token and does not replace yours. We store nothing,
     * so it is the caller's to hold from here.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyPassword(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyPasswordRequest request
    ) {

        return ApiResponse.success(abhaNumberPasswordService.verifyPassword(sessionToken, request));
    }
}
