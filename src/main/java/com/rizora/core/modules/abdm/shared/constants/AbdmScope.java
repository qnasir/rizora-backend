package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code scope} values. A scope says what the OTP is <em>for</em>; the same
 * {@code /enrollment/request/otp} endpoint serves several flows and only the scope tells them apart.
 * <p>
 * Mostly. {@link #LINK} and {@link #DE_LINK} are not that at all — they name an <em>action</em>, and
 * they are the only two here that do. See their note.
 */
public final class AbdmScope {

    private AbdmScope() {}

    /** Enrolling a new ABHA. */
    public static final String ABHA_ENROL = "abha-enrol";

    /**
     * Verifying an existing ABHA — logging the citizen in, rather than creating them. Names the flow;
     * the scope alongside it says which credential is being checked ({@link #AADHAAR_VERIFY},
     * {@link #MOBILE_VERIFY}, and so on).
     */
    public static final String ABHA_LOGIN = "abha-login";

    /**
     * Proving the citizen owns the Aadhaar behind the ABHA, via a UIDAI OTP. Never sent alone — it
     * narrows {@link #ABHA_LOGIN}.
     */
    public static final String AADHAAR_VERIFY = "aadhaar-verify";

    /**
     * Proving the citizen knows the password on their ABHA. Narrows {@link #ABHA_LOGIN}, like the two
     * above — but unlike them there is no OTP and so no transaction behind it.
     */
    public static final String PASSWORD_VERIFY = "password-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by a face capture checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     * <p>
     * Note it names <em>Aadhaar</em>, not the ABHA: the face is matched against UIDAI's record, which is
     * why this flow still asks for {@code otpSystem: "aadhaar"} even though no OTP is sent anywhere.
     */
    public static final String AADHAAR_FACE_VERIFY = "aadhaar-face-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by a fingerprint checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     * <p>
     * Note the inconsistency, which is ABDM's and not ours: the scope says {@code bio} where the face's
     * says {@code face}. Their auth method for a fingerprint is {@code bio} too — they name this one
     * after the mechanism and the other biometrics after the trait.
     */
    public static final String AADHAAR_BIO_VERIFY = "aadhaar-bio-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by an iris scan checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     */
    public static final String AADHAAR_IRIS_VERIFY = "aadhaar-iris-verify";

    /**
     * Logging in by ABHA <em>address</em> — the citizen's {@code someone@sbx} handle.
     * <p>
     * A different scope from {@link #ABHA_LOGIN}, and not interchangeable with it: this one belongs to
     * ABDM's PHR endpoints ({@code /phr/web/login/...}), where an ABHA address rather than an ABHA
     * number identifies the citizen. Sending {@code abha-login} there, or this on the profile endpoints,
     * is rejected.
     */
    public static final String ABHA_ADDRESS_LOGIN = "abha-address-login";

    /**
     * Looking an ABHA up from a mobile number, when the caller does not know the ABHA number.
     * <p>
     * <strong>Sent on the way in and dropped on the way out.</strong> The Find-ABHA flow carries this
     * alongside {@code abha-login} when it requests the OTP, and then <em>omits</em> it when it verifies
     * the OTP — the two halves of that transaction deliberately do not agree on the scope. That is
     * unique to this flow, contradicts the rule every other login here follows, and it is ABDM's, not
     * ours: all six of their sample bodies do it.
     */
    public static final String SEARCH_ABHA = "search-abha";

    /**
     * Retrieving the enrolment number of an ABHA that was created but never completed.
     * <p>
     * <strong>A third scope, sent on both halves — and there is the contrast worth holding on to.</strong>
     * Find-ABHA also adds a third scope ({@link #SEARCH_ABHA}) to a mobile-OTP login, and <em>drops it on
     * the verify</em>. This one is added the same way and <em>kept</em>. Two flows, both built on the same
     * two-scope login, and their third scopes behave in opposite ways:
     * <pre>
     *   find-abha   request: [abha-login, search-abha, mobile-verify]
     *               verify:  [abha-login,              mobile-verify]   ← dropped
     *
     *   retrieval   request: [abha-login, mobile-verify, retrieval]
     *               verify:  [abha-login, mobile-verify, retrieval]     ← kept
     * </pre>
     * Neither is derivable from the other, and getting it wrong fails as a rejected OTP rather than as a
     * scope error. Both are ABDM's, and both are held in one place per flow so the two halves cannot
     * disagree by accident.
     * <p>
     * Note also the position: ABDM writes this one <em>last</em> and {@code search-abha} in the middle. We
     * copy the order they use, since nothing says a scope list is unordered.
     */
    public static final String RETRIEVAL = "retrieval";

    /** Acting on an existing ABHA's profile, rather than creating one. */
    public static final String ABHA_PROFILE = "abha-profile";

    /**
     * <strong>Deleting the citizen's ABHA. There is no undo.</strong>
     * <p>
     * The single most dangerous word in this class, and the least distinguishable. Compare the request
     * that opens a delete with the one that opens a re-KYC:
     * <pre>
     *   re-kyc  → {"scope": ["abha-profile", "re-kyc"], "loginHint": "abha-number", "otpSystem": "aadhaar"}
     *   delete  → {"scope": ["abha-profile", "delete"], "loginHint": "abha-number", "otpSystem": "aadhaar"}
     * </pre>
     * Same endpoint. Same hint. Same OTP system. Same phone rings, with the same six digits on it. One
     * refreshes a citizen's KYC and the other destroys their health identity, and <strong>the only thing
     * in the entire request that says which is this word</strong>.
     * <p>
     * Nothing about a wrong choice here fails: ABDM would answer 200 and the citizen's ABHA would be gone.
     * So the scope is never assembled from a caller's field anywhere in Rizora — the deleting endpoints are
     * their own URLs, and the constant is reached from exactly one place.
     */
    public static final String DELETE = "delete";

    /**
     * Deactivating the citizen's ABHA — switching it off, not destroying it.
     * <p>
     * <strong>One word from {@link #DELETE}, and the difference is everything.</strong> A deactivated ABHA
     * still exists and can be switched back on; a deleted one is gone. The two requests are otherwise
     * byte-identical — same endpoint, same hint, same OTP system, the same code on the same phone, the same
     * {@code reasons} array:
     * <pre>
     *   de-activate → reversible. The citizen can come back.
     *   delete      → not. Nobody can.
     * </pre>
     * Neither fails if you pick the wrong one. So the word is never assembled from anything a caller sends:
     * it comes from which URL they called, and the two URLs say plainly which they are.
     * <p>
     * Note the hyphen — {@code de-activate}, matching ABDM's {@code de-link} and unlike their unhyphenated
     * {@code linkAndDelink} path. Theirs, all of it.
     */
    public static final String DEACTIVATE = "de-activate";

    /**
     * Switching a deactivated ABHA back on.
     * <p>
     * <strong>It is not the mirror image of {@link #DEACTIVATE}, and reading it as one will lead you
     * wrong.</strong> Deactivating is a <em>profile</em> action: it narrows {@link #ABHA_PROFILE}, runs on
     * {@code /profile/account/...}, and needs the citizen's token. Reactivating narrows
     * {@link #ABHA_LOGIN}, runs on {@code /profile/login/...}, and carries <strong>no citizen token at
     * all</strong>.
     * <pre>
     *   de-activate → ["abha-profile", "de-activate"]                   on /profile/account/verify
     *   re-activate → ["abha-login", "aadhaar-verify", "re-activate"]   on /profile/login/verify
     * </pre>
     * That asymmetry is not ABDM being careless. A citizen whose ABHA is switched off cannot hold a valid
     * token for it — so there is nothing to authenticate them with, and reactivating has to <em>be</em> a
     * login. The verify answers with the token they could not have had.
     * <p>
     * Like {@link #RETRIEVAL}, this is a third scope on a login and it is <strong>kept</strong> on the
     * verify, where {@link #SEARCH_ABHA} is dropped. Three flows built the same way, two rules between them.
     */
    public static final String RE_ACTIVATE = "re-activate";

    /**
     * Setting or changing the password on an ABHA. Narrows {@link #ABHA_PROFILE}.
     * <p>
     * <strong>Not {@link #PASSWORD_VERIFY}, which is its opposite.</strong> That one checks a password the
     * citizen already has, so they can log in. This one replaces it. They are two words apart, they travel
     * to different endpoints, and both put {@code authMethods: ["password"]} on the wire — so the scope is
     * the only thing in either request that says whether a password is being <em>proved</em> or
     * <em>overwritten</em>.
     */
    public static final String CHANGE_PASSWORD = "change-password";

    /**
     * Re-running the citizen's KYC against UIDAI — refreshing the Aadhaar-backed details on an ABHA that
     * already exists. Narrows {@link #ABHA_PROFILE}.
     * <p>
     * It shares its two endpoints with the contact updates, and looks like them, and is not like them:
     * this one is checked by <strong>UIDAI</strong> ({@code otpSystem: "aadhaar"}), where updating an
     * email or a mobile is checked by ABDM's own sender. The OTP lands on the Aadhaar-linked phone, not on
     * the number the citizen just typed in — which is the whole point of a KYC refresh, and a real
     * obstacle for a citizen who no longer holds that phone.
     */
    public static final String RE_KYC = "re-kyc";

    /**
     * Proving the citizen owns a mobile number. Never sent alone — it narrows a broader scope, so ABDM
     * expects it alongside the one naming the flow: with {@link #ABHA_ENROL} when a mobile is being
     * added to an enrolment, and with {@link #ABHA_LOGIN} when an ABHA-registered mobile is being used
     * to verify an existing ABHA. Same scope, two different flows — the scope beside it decides which.
     */
    public static final String MOBILE_VERIFY = "mobile-verify";

    /**
     * Proving the citizen owns an email address by a link ABDM mails them. Narrows {@link #ABHA_PROFILE}.
     * <p>
     * <strong>Not {@link #EMAIL_VERIFY}.</strong> See the note there — these two are one word apart and
     * belong to different mechanisms.
     */
    public static final String EMAIL_LINK_VERIFY = "email-link-verify";

    /**
     * Proving the citizen owns an email address by an OTP. Narrows {@link #ABHA_PROFILE}.
     * <p>
     * <strong>Read this beside {@link #EMAIL_LINK_VERIFY}, because they are not the same and they read
     * almost identically.</strong> ABDM offers two ways to attach an email to a profile:
     * <pre>
     *   email-verify       → an OTP, on /profile/account/request/otp + /profile/account/verify
     *   email-link-verify  → a link ABDM mails, on /profile/account/request/emailVerificationLink
     * </pre>
     * Different scope, different endpoint, different thing arriving in the citizen's inbox. Neither is
     * accepted where the other belongs, and the word that separates them is {@code link}.
     */
    public static final String EMAIL_VERIFY = "email-verify";

    /**
     * Marks an enrolment as going through the driving-licence route. The DL flow shares ABDM's
     * enrolment endpoints with the Aadhaar one, and this is the only thing in the request that tells
     * them apart — leave it off and the same call is read as an Aadhaar enrolment.
     */
    public static final String DL_FLOW = "dl-flow";

    /**
     * Attaching an ABHA to a benefit scheme.
     * <p>
     * <strong>Read this before treating it like the scopes above.</strong> Every other constant in this
     * class describes what a citizen is <em>proving</em>. This one, and {@link #DE_LINK}, describe what
     * is being <em>done</em> — they are a verb in a field named for a noun. ABDM's benefit endpoint takes
     * link and de-link on one path, and the scope is the only thing in the entire request that separates
     * them.
     * <p>
     * That is worth stating plainly because of what it costs to get wrong: swap this for {@link #DE_LINK}
     * and the call still succeeds. It simply does the opposite thing to a real citizen's real ABHA. No
     * other scope in this file has that property, so no habit formed on the others protects you here.
     */
    public static final String LINK = "link";

    /**
     * Taking an ABHA off a benefit scheme. The destructive twin of {@link #LINK} — same endpoint, same
     * body, one word apart. See the note there.
     * <p>
     * Note the hyphen: {@code de-link}, where the path it is posted to spells the same idea
     * {@code linkAndDelink}, unhyphenated. Both are ABDM's.
     */
    public static final String DE_LINK = "de-link";

    /**
     * Asking what a citizen's standing is against a benefit scheme. An action, like {@link #LINK} and
     * {@link #DE_LINK}, and the harmless one of the three.
     * <p>
     * <strong>This is not {@link #SEARCH_ABHA}, and the two are a genuine trap.</strong> They read almost
     * the same, they are both called "search", and they belong to different endpoints in different flows:
     * <pre>
     *   search       → /profile/benefit/search   — what benefits does this citizen have?
     *   search-abha  → /profile/login/request/otp — which ABHAs exist on this mobile number?
     * </pre>
     * Neither is accepted where the other belongs. Reach for the one whose endpoint you are calling, not
     * the one whose name you half-remember.
     */
    public static final String SEARCH = "search";
}
