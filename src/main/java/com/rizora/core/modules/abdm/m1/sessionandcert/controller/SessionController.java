package com.rizora.core.modules.abdm.m1.sessionandcert.controller;

import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.sessionandcert.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/session")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping("/token")
    public ApiResponse<JsonNode> generateToken(
            @Valid @RequestBody SessionTokenRequest request
    ) {

        return ApiResponse.success(sessionService.generateToken(request));
    }
}
