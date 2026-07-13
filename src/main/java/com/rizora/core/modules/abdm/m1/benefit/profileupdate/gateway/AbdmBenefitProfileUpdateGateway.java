package com.rizora.core.modules.abdm.m1.benefit.profileupdate.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.abdm.AbdmBenefitProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.request.BenefitProfileUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Translates a benefit profile update into ABDM's call. Responses go back to the caller untouched.
 * <p>
 * <strong>The same path as the child update, and a different benefit header.</strong> Both are
 * {@code PATCH /profile/account}; ABDM's sample for the child sends {@code Benefit-Name} and their sample
 * for this one sends {@code BENEFIT_NAME}. Underscore and hyphen are different HTTP headers, so those are
 * two different requests, not two spellings of one.
 * <p>
 * That is a contradiction in ABDM's own collection and not something we can reason our way out of. Each
 * gateway sends what its own sample sends. If one of the two turns out to be their typo, the fix is one
 * constant here — and until a sandbox call says which, copying them is the only honest option.
 * <p>
 * Nothing here is encrypted, and no citizen token is sent: the ABHA number in the body is what names the
 * citizen.
 */
@Component
@RequiredArgsConstructor
public class AbdmBenefitProfileUpdateGateway {

    private final AbdmClient abdmClient;

    /**
     * Updates the citizen's profile against the scheme.
     * <p>
     * {@code accountStatus} is relayed exactly as the hospital sent it. We know one valid value —
     * {@code ACTIVE} — and inventing an allow-list from that one sighting would reject any status ABDM
     * later adds. The cost of that openness is stated where hospitals will read it: a value meaning
     * <em>deactivated</em> will deactivate a real citizen, and ABDM will answer 200.
     */
    public JsonNode updateProfile(String sessionToken, BenefitProfileUpdateRequest request) {

        AbdmBenefitProfileUpdateRequest abdmRequest = new AbdmBenefitProfileUpdateRequest(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                request.getMobile(),
                request.getAccountStatus(),
                request.getProfilePhoto()
        );

        return abdmClient.patch(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME, request.getBenefitName()),
                JsonNode.class
        );
    }
}
