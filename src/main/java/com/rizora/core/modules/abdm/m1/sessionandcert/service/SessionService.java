package com.rizora.core.modules.abdm.m1.sessionandcert.service;

import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.sessionandcert.gateway.AbdmSessionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final AbdmSessionGateway abdmSessionGateway;

    public JsonNode generateToken(SessionTokenRequest request) {

        return abdmSessionGateway.generateToken(request);
    }
}
