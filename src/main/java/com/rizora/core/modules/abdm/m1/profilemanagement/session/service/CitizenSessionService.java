package com.rizora.core.modules.abdm.m1.profilemanagement.session.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.profilemanagement.session.gateway.AbdmCitizenSessionGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CitizenSessionService {

    private final AbdmCitizenSessionGateway abdmCitizenSessionGateway;

    /** Ends the citizen's session. Their ABHA token stops working. */
    public JsonNode logout(String sessionToken, String abhaToken) {

        return abdmCitizenSessionGateway.logout(sessionToken, abhaToken);
    }

    /** Renews the citizen's ABHA token from their refresh token. Takes no ABHA token — see the gateway. */
    public JsonNode refreshToken(String sessionToken, String refreshToken) {

        return abdmCitizenSessionGateway.refreshToken(sessionToken, refreshToken);
    }
}
