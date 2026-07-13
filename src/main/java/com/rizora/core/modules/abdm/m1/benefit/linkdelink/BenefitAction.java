package com.rizora.core.modules.abdm.m1.benefit.linkdelink;

import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Whether an ABHA is being put onto a benefit scheme or taken off it.
 * <p>
 * <strong>One ABDM endpoint does both</strong>, and the {@code scope} in the body is the only thing that
 * says which. Everything else about the two calls — the path, the headers, the identifier, the
 * encryption — is identical. There is no second URL to get wrong, no verb to get wrong, no missing field
 * to catch it: send {@code de-link} where you meant {@code link} and ABDM will cheerfully de-link a real
 * citizen and answer 200.
 * <p>
 * That is why Rizora does <em>not</em> take this as a field. It is in the URL — {@code /benefit/link} and
 * {@code /benefit/de-link} are two endpoints here, and a hospital chooses between them by choosing what
 * to call. A typo in a JSON value can no longer reverse the meaning of a request; a typo in a path is a
 * 404. The enum exists to carry that choice inward, not to let a caller make it.
 */
@Getter
@RequiredArgsConstructor
public enum BenefitAction {

    /** Attach the ABHA to the scheme named in {@code BENEFIT_NAME}. */
    LINK(AbdmScope.LINK),

    /** Take the ABHA off it. The destructive one — see the note on this class. */
    DE_LINK(AbdmScope.DE_LINK);

    private final String scopeValue;

    /** ABDM wants it as a list, and there is never more than one. */
    public List<String> scope() {
        return List.of(scopeValue);
    }
}
