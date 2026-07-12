package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.dto.request.FingerprintLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.service.AbhaNumberFingerprintService;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their ABHA number and a fingerprint, matched against UIDAI's record.
 * <p>
 * Identical in shape to the face login beside it — open a transaction, then send the capture. The only
 * differences are ABDM's, and they are all in the names: scope {@code aadhaar-bio-verify}, auth method
 * {@code bio}, PID field {@code fingerPrintAuthPid}.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-number/fingerprint")
@RequiredArgsConstructor
public class AbhaNumberFingerprintController {

    private final AbhaNumberFingerprintService abhaNumberFingerprintService;

    /**
     * Opens the fingerprint login.
     * <p>
     * No OTP is sent to anyone, despite the ABDM endpoint behind this being their {@code request/otp}.
     * All this call does is hand back a {@code txnId} for the capture to quote. Hold on to it: we store
     * nothing, so if it is lost the login has to start again.
     */
    @PostMapping("/request")
    public ApiResponse<JsonNode> requestLogin(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaNumberRequest request
    ) {

        return ApiResponse.success(abhaNumberFingerprintService.requestLogin(sessionToken, request));
    }

    /**
     * Sends the fingerprint capture and completes the verification.
     * <p>
     * Send the PID block <strong>exactly as your device produced it</strong>. It is already encrypted and
     * signed by the device under UIDAI's rules, and we relay it untouched — encrypting it again destroys
     * it, and ABDM's rejection will not tell you that is what happened.
     * <p>
     * ABDM's response carries a {@code token}: the citizen's own ABHA token, what {@code X-ABHA-Token}
     * wants on a profile call. It is not a session token and does not replace yours.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyFingerprint(
            @SessionToken String sessionToken,
            @Valid @RequestBody FingerprintLoginRequest request
    ) {

        return ApiResponse.success(abhaNumberFingerprintService.verifyFingerprint(sessionToken, request));
    }
}
