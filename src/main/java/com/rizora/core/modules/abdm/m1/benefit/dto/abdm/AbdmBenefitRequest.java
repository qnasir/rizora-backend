package com.rizora.core.modules.abdm.m1.benefit.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * The body every POST to ABDM's benefit APIs sends — {@code linkAndDelink} and {@code search} alike.
 * <p>
 * The three fields are the same three in both, and only the {@code scope} differs: {@code link},
 * {@code de-link} or {@code search}. That is why this record sits at the benefit parent rather than in
 * either module — the shape is genuinely shared, even though what the two calls <em>do</em> could hardly
 * be further apart.
 * <p>
 * Two shapes, not one, and the difference is structural rather than a matter of which fields are filled
 * in: identified by the citizen's token, the body is <em>only</em> a scope; identified by an ABHA number
 * or an xmlUid, it also carries the hint and the encrypted id. The factories are what keep those two
 * apart — there is no way to reach a body that names a login hint and forgets the id beside it, or that
 * sends an id while relying on the token.
 * <p>
 * The scheme itself is not in here at all. It travels in the {@code BENEFIT_NAME} header.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AbdmBenefitRequest(List<String> scope, String loginHint, String loginId) {

    /**
     * The citizen is identified by their own token in the {@code X-token} header, so the body says
     * nothing about who they are — {@code loginHint} and {@code loginId} are omitted entirely, not sent
     * as nulls.
     */
    public static AbdmBenefitRequest byCitizenToken(List<String> scope) {

        return new AbdmBenefitRequest(scope, null, null);
    }

    /** The citizen is named in the body: an ABHA number or an xmlUid, encrypted, and the hint saying which. */
    public static AbdmBenefitRequest byLoginId(List<String> scope, String loginHint, String loginId) {

        return new AbdmBenefitRequest(scope, loginHint, loginId);
    }
}
