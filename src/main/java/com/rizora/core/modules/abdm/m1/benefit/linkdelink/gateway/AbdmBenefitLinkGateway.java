package com.rizora.core.modules.abdm.m1.benefit.linkdelink.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitAction;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.dto.abdm.AbdmBenefitRequest;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request.BenefitLinkRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Translates a benefit link or de-link into ABDM's call. Responses go back to the caller untouched.
 * <p>
 * <strong>One ABDM endpoint, six requests.</strong> Three ways of naming the citizen, times two actions,
 * and every one of them is a POST to the same path. Nothing in the URL distinguishes them: the action is
 * a word in the body, and the identification is the presence or absence of two fields beside it. This
 * class is where that collapses back down to something a caller cannot get wrong — they choose an
 * endpoint and an {@code identifier}, and the six bodies are assembled here.
 * <p>
 * It is also the first gateway to send ABDM a header that is not a token: {@code BENEFIT_NAME}, which
 * names the scheme. It arrives from the hospital as an ordinary body field, because that is what it is,
 * and becomes a header only here.
 */
@Component
@RequiredArgsConstructor
public class AbdmBenefitLinkGateway {

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Links the ABHA to the scheme, or takes it off it — {@code action} decides, and it is the only
     * thing in the request that does.
     * <p>
     * The citizen's token is sent <strong>only</strong> when they are the thing identifying themselves.
     * That restraint is deliberate: if a caller sends an ABHA number <em>and</em> a citizen's token, and
     * we forwarded both, ABDM would have two answers to "who is this" and we would not know which it
     * preferred. It could quietly act on the token's citizen while the hospital believed it was acting on
     * the number's. So only one identification ever leaves here, and the service rejects a request that
     * offers two.
     */
    public JsonNode linkOrDelink(
            String sessionToken,
            String abhaToken,
            BenefitAction action,
            BenefitLinkRequest request
    ) {

        BenefitIdentifier identifier = request.getIdentifier();
        List<String> scope = action.scope();

        AbdmBenefitRequest abdmRequest = switch (identifier) {

            // No identifier in the body at all — the X-token header is the identification.
            case ABHA_TOKEN -> AbdmBenefitRequest.byCitizenToken(scope);

            case ABHA_NUMBER -> AbdmBenefitRequest.byLoginId(
                    scope,
                    identifier.getLoginHint(),
                    abdmEncryptionService.encrypt(
                            AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                            sessionToken
                    )
            );

            case XML_UID -> AbdmBenefitRequest.byLoginId(
                    scope,
                    identifier.getLoginHint(),
                    abdmEncryptionService.encrypt(request.getXmlUid(), sessionToken)
            );
        };

        AbdmTokens tokens = identifier.isCitizenToken()
                ? AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
                : AbdmTokens.session(sessionToken);

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_BENEFIT_LINK_DELINK,
                abdmRequest,
                tokens,
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME, request.getBenefitName()),
                JsonNode.class
        );
    }
}
