package com.rizora.core.modules.abdm.shared.dto.abdm;

/**
 * The consent block ABDM requires on any call that acts on a citizen's behalf.
 * <p>
 * Shared rather than owned by the enrolment module: several ABDM APIs carry this same block, and
 * ABDM revises the consent <em>version</em> from time to time. When they do, it changes here once.
 *
 * @param code    which consent the citizen gave
 * @param version the version of that consent text they agreed to
 */
public record AbdmConsent(String code, String version) {

    private static final String ABHA_ENROLMENT_CODE = "abha-enrollment";
    private static final String ABHA_ENROLMENT_VERSION = "1.4";

    /** The consent a citizen gives when enrolling for an ABHA. */
    public static AbdmConsent abhaEnrolment() {
        return new AbdmConsent(ABHA_ENROLMENT_CODE, ABHA_ENROLMENT_VERSION);
    }
}
