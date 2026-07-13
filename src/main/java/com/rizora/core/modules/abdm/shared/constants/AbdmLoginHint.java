package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code loginHint} — what the {@code loginId} field holds.
 * <p>
 * Deliberately <em>not</em> paired with an {@link AbdmOtpSystem} here, unlike {@link IdentifierType}.
 * In the enrolment flows the two always travel together (an Aadhaar identifier means a UIDAI OTP), but
 * verification breaks that: an ABHA number can be verified by an OTP from UIDAI <em>or</em> one from
 * ABDM's own sender, with the same hint either way. Which system sends it is the caller's choice, not
 * a property of the identifier — so the two are kept apart and each flow states both.
 */
public final class AbdmLoginHint {

    private AbdmLoginHint() {}

    public static final String AADHAAR = "aadhaar";

    public static final String MOBILE = "mobile";

    public static final String EMAIL = "email";

    /** The citizen's 14-digit ABHA number. */
    public static final String ABHA_NUMBER = "abha-number";

    /**
     * The citizen's ABHA address — {@code someone@sbx}, the handle they log into their own health record
     * with. Not the same as an ABHA <em>number</em>, and it lives on a different family of ABDM
     * endpoints: {@code /phr/web/login/...} rather than {@code /profile/...}.
     */
    public static final String ABHA_ADDRESS = "abha-address";

    /**
     * The odd one out, and worth pausing on: the {@code loginId} beside this hint is <strong>not an
     * identifier at all</strong>. It is a <em>position in a list</em> — which of the ABHAs a search just
     * returned the caller means.
     * <p>
     * Used only by the Find-ABHA flow, where a mobile number is searched, several accounts may come back,
     * and the caller names one by its index. The index is RSA-encrypted like any other loginId, which is
     * pure ceremony — there is nothing secret about the number 0 — but ABDM requires it.
     */
    public static final String INDEX = "index";

    /**
     * The UID from an Aadhaar offline e-KYC XML — used by the benefit APIs to name a citizen who is
     * being linked to a scheme.
     * <p>
     * Note the spelling. Every other hint in this class is kebab-case; this one is camelCase, and ABDM
     * means it — {@code xmlUid}, not {@code xml-uid}. There is no rule to infer here, only a value to
     * copy, which is exactly why it is written down once rather than typed at the call site.
     */
    public static final String XML_UID = "xmlUid";

    /**
     * The strangest hint ABDM has, and it is worth understanding before using it.
     * <p>
     * Every other constant in this class names something that <strong>identifies</strong> the citizen — an
     * Aadhaar, a mobile, an ABHA number. Even {@link #INDEX}, the odd one, at least points at a citizen in
     * a list. This one does not identify anybody. <strong>The {@code loginId} beside it is the citizen's
     * new password</strong> — a secret being <em>set</em>, riding in the field reserved for saying who you
     * are.
     * <p>
     * Used only when changing a password by OTP: the new password is sent with the request for the code,
     * ABDM holds it against the transaction, and the OTP that follows is what commits it. So the citizen
     * is identified by their {@code X-token} and by the OTP — never by this.
     */
    public static final String PASSWORD = "password";
}
