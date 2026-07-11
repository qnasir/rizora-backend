package com.rizora.core.modules.session.service;

import com.rizora.core.modules.session.dto.request.SessionTokenRequest;
import com.rizora.core.modules.session.gateway.AbdmSessionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final AbdmSessionGateway abdmSessionGateway;

    public ResponseEntity<?> generateToken(
            SessionTokenRequest request
    ) {

        return abdmSessionGateway.generateToken(request);
    }
}