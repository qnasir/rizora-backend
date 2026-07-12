package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.dto.request.FaceLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.service.AbhaNumberFaceService;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their ABHA number and a face capture, matched against UIDAI's record.
 * <p>
 * Two calls, and the shape is the OTP flows' — open a transaction, then close it — with the capture
 * standing in for the code. Nothing the citizen receives; the device produces the proof.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-number/face")
@RequiredArgsConstructor
public class AbhaNumberFaceController {

    private final AbhaNumberFaceService abhaNumberFaceService;

    /**
     * Opens the face login.
     * <p>
     * No OTP is sent to anyone — despite the ABDM endpoint behind this being their {@code request/otp}.
     * All this call does is hand back a {@code txnId} for the capture to quote. Hold on to it: we store
     * nothing, so if it is lost the login has to start again.
     */
    @PostMapping("/request")
    public ApiResponse<JsonNode> requestLogin(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaNumberRequest request
    ) {

        return ApiResponse.success(abhaNumberFaceService.requestLogin(sessionToken, request));
    }

    /**
     * Sends the face capture and completes the verification.
     * <p>
     * Send the PID block <strong>exactly as your device produced it</strong>. It is already encrypted and
     * signed by the device under UIDAI's rules, and we relay it untouched — encrypting it again destroys
     * it, and ABDM's rejection will not tell you that is what happened.
     * <p>
     * ABDM's response carries a {@code token}: the citizen's own ABHA token, what {@code X-ABHA-Token}
     * wants on a profile call. It is not a session token and does not replace yours.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyFace(
            @SessionToken String sessionToken,
            @Valid @RequestBody FaceLoginRequest request
    ) {

        return ApiResponse.success(abhaNumberFaceService.verifyFace(sessionToken, request));
    }
}
