package com.rizora.core.modules.session.gateway;

import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.modules.session.dto.abdm.AbdmSessionTokenRequest;
import com.rizora.core.modules.session.dto.request.SessionTokenRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbdmSessionGateway {

    private final AbdmClient abdmClient;

    public ResponseEntity<?> generateToken(SessionTokenRequest request) {

        AbdmSessionTokenRequest abdmRequest =
                new AbdmSessionTokenRequest(
                        request.getClientId(),
                        request.getClientSecret(),
                        "client_credentials"
                );

        return abdmClient.post(
                AbdmEndpoints.SESSION_TOKEN,
                abdmRequest
        );
    }
}