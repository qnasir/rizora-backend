package com.rizora.core.modules.abdm.m1.sessionandcert.controller;

import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.sessionandcert.dto.response.PublicKeyResponse;
import com.rizora.core.modules.abdm.m1.sessionandcert.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes ABDM's public key. Hospitals do not need this to use Rizora — we encrypt on their
 * behalf — but it is here for anyone who wants to encrypt on their own side or verify ours.
 */
@RestController
@RequestMapping("/api/v1/certificate")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @GetMapping("/public-key")
    public ApiResponse<PublicKeyResponse> getPublicKey(@SessionToken String sessionToken) {

        return ApiResponse.success(certificateService.getPublicKey(sessionToken));
    }
}
