package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.request.OnShareRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.gateway.AbdmPatientShareGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PatientShareService {

    private final AbdmPatientShareGateway abdmPatientShareGateway;

    /**
     * Acknowledges a profile ABDM pushed at the hospital.
     * <p>
     * Nothing to cross-check — every field's shape is settled by the annotations on
     * {@link OnShareRequest}, and the one field that can be <em>wrong</em> rather than malformed is the
     * {@code requestId}, which only ABDM can judge.
     */
    public JsonNode onShare(String sessionToken, OnShareRequest request) {

        return abdmPatientShareGateway.onShare(sessionToken, request);
    }
}
