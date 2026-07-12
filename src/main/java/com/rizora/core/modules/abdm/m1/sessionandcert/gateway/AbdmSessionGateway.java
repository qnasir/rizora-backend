package com.rizora.core.modules.abdm.m1.sessionandcert.gateway;

import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSessionTokenRequest;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AbdmSessionGateway {

    private static final String GRANT_TYPE_CLIENT_CREDENTIALS = "client_credentials";

    private final AbdmClient abdmClient;

    public JsonNode generateToken(SessionTokenRequest request) {

        AbdmSessionTokenRequest abdmRequest = new AbdmSessionTokenRequest(
                request.getClientId(),
                request.getClientSecret(),
                GRANT_TYPE_CLIENT_CREDENTIALS
        );

        return abdmClient.post(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.SESSION_TOKEN,
                abdmRequest,
                JsonNode.class
        );
    }
}
