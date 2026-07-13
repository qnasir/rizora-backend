package com.rizora.core.modules.abdm.m1.benefit.childabha.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.CreateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.UpdateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.gateway.AbdmChildAbhaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChildAbhaService {

    private final AbdmChildAbhaGateway abdmChildAbhaGateway;

    /** Lists the children under the parent whose token this carries. */
    public JsonNode listChildren(String sessionToken, String parentAbhaToken, String benefitName) {

        return abdmChildAbhaGateway.listChildren(sessionToken, parentAbhaToken, benefitName);
    }

    /** Creates the child's ABHA under the authenticated parent. */
    public JsonNode createChild(
            String sessionToken,
            String parentAbhaToken,
            CreateChildAbhaRequest request
    ) {

        return abdmChildAbhaGateway.createChild(sessionToken, parentAbhaToken, request);
    }

    /**
     * Corrects the child's details.
     * <p>
     * Takes no parent token, and that is not an omission — see the gateway. The child is named by their
     * ABHA number, and ABDM asks for no citizen token on this call.
     */
    public JsonNode updateChild(String sessionToken, UpdateChildAbhaRequest request) {

        return abdmChildAbhaGateway.updateChild(sessionToken, request);
    }
}
