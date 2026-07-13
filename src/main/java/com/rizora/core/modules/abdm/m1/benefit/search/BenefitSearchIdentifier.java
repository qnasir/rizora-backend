package com.rizora.core.modules.abdm.m1.benefit.search;

import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which citizen a benefit search is about.
 * <p>
 * <strong>Two, where linking has three.</strong> ABDM offers no way to search by the citizen's own token
 * — their samples name the citizen by ABHA number or by xmlUid, and that is all. So this is a separate
 * enum from {@code BenefitIdentifier} rather than a reuse of it, even though two of the three constants
 * would have matched exactly.
 * <p>
 * The alternative was to share the enum and reject {@code ABHA_TOKEN} at runtime with a message. That
 * would have been less code and a worse contract: a hospital could write the call, compile it, ship it,
 * and discover in production that a value their tooling offered them was never valid here. A missing
 * constant tells them at the point where it costs nothing to learn.
 * <p>
 * If ABDM adds a token-based search, this becomes a third constant and one more case in the gateway. That
 * is the cheap direction to be wrong in.
 */
@Getter
@RequiredArgsConstructor
public enum BenefitSearchIdentifier {

    /** The citizen's 14-digit ABHA number, encrypted, in {@code loginId}. */
    ABHA_NUMBER(AbdmLoginHint.ABHA_NUMBER),

    /** The UID from an Aadhaar offline e-KYC XML, encrypted, in {@code loginId}. */
    XML_UID(AbdmLoginHint.XML_UID);

    /** ABDM's {@code loginHint}. Never null here — unlike linking, every search names its citizen in the body. */
    private final String loginHint;
}
