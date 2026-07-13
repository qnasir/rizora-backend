package com.rizora.core.modules.abdm.m1.benefit.demoauth.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.dto.request.DemoAuthEnrolRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Translates a demographic enrolment into ABDM's call. Responses go back to the caller untouched.
 * <p>
 * <strong>The same endpoint the ordinary Aadhaar enrolment posts to</strong> —
 * {@code /enrollment/enrol/byAadhaar} — with a different block inside {@code authData}. Only
 * {@code authMethods: ["demo_auth"]} tells ABDM which of the six enrolments this is.
 * <p>
 * Two things here are not what the neighbouring flows would lead you to expect, and both are ABDM's:
 * <ul>
 *   <li>the Aadhaar number is {@code aadhaarNumber} in this block, where the biometric blocks on the same
 *       endpoint call it {@code aadhaar};</li>
 *   <li>the scheme header is {@code Benefit-Name} — hyphenated — where the link and search calls spell
 *       the same header {@code BENEFIT_NAME}, with an underscore. Those are two different headers, not
 *       two spellings of one.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class AbdmDemoAuthGateway {

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Enrols the citizen by matching their demographics against UIDAI.
     * <p>
     * The Aadhaar number is the only field encrypted. Everything else — name, gender, date of birth,
     * address, and the photo — goes in plaintext, because ABDM asks for it that way and because the photo
     * physically cannot be RSA-encrypted at all.
     * <p>
     * No citizen token is involved: this call <em>creates</em> the citizen's ABHA, so there is none yet.
     */
    public JsonNode enrol(String sessionToken, DemoAuthEnrolRequest request) {

        String encryptedAadhaar =
                abdmEncryptionService.encrypt(request.getAadhaarNumber(), sessionToken);

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byDemoAuth(
                new AbdmEnrolByAadhaarRequest.DemoAuth(
                        encryptedAadhaar,
                        request.getName(),
                        request.getGender(),
                        request.getDateOfBirth(),
                        request.getMobile(),
                        request.getAddress(),
                        request.getPincode(),
                        request.getDistrictCode(),
                        request.getStateCode(),
                        request.getProfilePhoto()
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME_HYPHENATED, request.getBenefitName()),
                JsonNode.class
        );
    }
}
