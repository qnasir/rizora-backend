package com.rizora.core.modules.abdm.m1.benefit.profileupdate.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.request.BenefitProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.gateway.AbdmBenefitProfileUpdateGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BenefitProfileUpdateService {

    private final AbdmBenefitProfileUpdateGateway abdmBenefitProfileUpdateGateway;

    /**
     * Updates the citizen's profile against a benefit scheme.
     * <p>
     * Nothing to cross-check: there is one way to make this call, and the annotations on
     * {@link BenefitProfileUpdateRequest} have already settled every field's shape. What they deliberately
     * do <em>not</em> settle is {@code accountStatus} — see the note there.
     */
    public JsonNode updateProfile(String sessionToken, BenefitProfileUpdateRequest request) {

        return abdmBenefitProfileUpdateGateway.updateProfile(sessionToken, request);
    }
}
