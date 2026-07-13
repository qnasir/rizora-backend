package com.rizora.core.modules.abdm.m1.benefit.demoauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.dto.request.DemoAuthEnrolRequest;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.gateway.AbdmDemoAuthGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DemoAuthService {

    private final AbdmDemoAuthGateway abdmDemoAuthGateway;

    /**
     * Enrols the citizen by demographic match. Nothing to cross-check here — there is only one way to
     * make this call, and the annotations on {@link DemoAuthEnrolRequest} have already settled the shape
     * of every field.
     */
    public JsonNode enrol(String sessionToken, DemoAuthEnrolRequest request) {

        return abdmDemoAuthGateway.enrol(sessionToken, request);
    }
}
