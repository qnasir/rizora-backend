package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.dto.request.VerifyPasswordRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.gateway.AbdmAbhaNumberPasswordGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AbhaNumberPasswordService {

    private final AbdmAbhaNumberPasswordGateway abdmAbhaNumberPasswordGateway;

    /**
     * Looks the ABHA up. Every field's shape is already settled by the annotations on
     * {@link AbhaNumberRequest}.
     */
    public JsonNode search(String sessionToken, AbhaNumberRequest request) {

        return abdmAbhaNumberPasswordGateway.search(sessionToken, request);
    }

    /**
     * Verifies the password. Every field's shape is already settled by the annotations on
     * {@link VerifyPasswordRequest}.
     */
    public JsonNode verifyPassword(String sessionToken, VerifyPasswordRequest request) {

        return abdmAbhaNumberPasswordGateway.verifyPassword(sessionToken, request);
    }
}
