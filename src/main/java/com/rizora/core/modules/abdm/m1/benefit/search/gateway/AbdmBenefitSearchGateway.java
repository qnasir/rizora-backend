package com.rizora.core.modules.abdm.m1.benefit.search.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.benefit.dto.abdm.AbdmBenefitRequest;
import com.rizora.core.modules.abdm.m1.benefit.search.BenefitSearchIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.search.dto.request.BenefitSearchRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Translates a benefit search into ABDM's calls. Responses go back to the caller untouched.
 * <p>
 * <strong>Two ABDM endpoints that answer the same question and agree on almost nothing.</strong> The POST
 * encrypts the citizen's identifier into a body and names the scheme in a header; the GET puts the ABHA
 * number in the URL, in plaintext, and sends no scheme at all. Same information, same API family, next to
 * each other in ABDM's own collection.
 * <p>
 * Nothing here reconciles that — there is nothing to reconcile it <em>to</em>. Both are copied as ABDM
 * has them, and the difference is stated rather than smoothed over, because a reader who assumed the two
 * were variants of one call would get the second one wrong in a way that still returns 200.
 */
@Component
@RequiredArgsConstructor
public class AbdmBenefitSearchGateway {

    /** An action, not a proof — and note it is {@code search}, never {@code search-abha}. */
    private static final List<String> SEARCH_SCOPE = List.of(AbdmScope.SEARCH);

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Asks what the citizen's standing is, naming them by an encrypted identifier in the body.
     * <p>
     * The identifier is RSA-encrypted, the scheme travels in {@code BENEFIT_NAME}, and no citizen token
     * is involved anywhere — ABDM offers no token-based search, so the only bearer on this call is ours.
     */
    public JsonNode search(String sessionToken, BenefitSearchRequest request) {

        BenefitSearchIdentifier identifier = request.getIdentifier();

        String plaintext = switch (identifier) {
            case ABHA_NUMBER -> AbhaNumberFormat.forAbdm(request.getAbhaNumber());
            case XML_UID -> request.getXmlUid();
        };

        AbdmBenefitRequest abdmRequest = AbdmBenefitRequest.byLoginId(
                SEARCH_SCOPE,
                identifier.getLoginHint(),
                abdmEncryptionService.encrypt(plaintext, sessionToken)
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_BENEFIT_SEARCH,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME, request.getBenefitName()),
                JsonNode.class
        );
    }

    /**
     * Asks the same question by ABHA number alone — a GET, with the number in the path.
     * <p>
     * <strong>The number goes out in plaintext, and that is ABDM's design, not an oversight of ours.</strong>
     * The POST above seals the identical value under RSA. Here it is a path segment, which means it will
     * sit in ABDM's access logs, in any proxy between us, and in ours if we ever log a URL. We relay it
     * because relaying it is the API — but it is the reason this method is not quietly folded into the one
     * above as "the same call, done simpler".
     * <p>
     * No {@code BENEFIT_NAME} either: ABDM's sample sends none, and the scheme is not named anywhere in
     * this request. What it answers with is therefore ABDM's to decide, not ours to narrow.
     * <p>
     * The hyphens go first. A number with them in would be a different URL, and a 404 or an empty answer
     * for a citizen who exists.
     */
    public JsonNode searchByAbhaNumber(String sessionToken, String abhaNumber) {

        String path = AbdmEndpoints.Abha.profileBenefitByAbhaNumber(AbhaNumberFormat.forAbdm(abhaNumber));

        return abdmClient.get(
                AbdmHost.ABHA,
                path,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
