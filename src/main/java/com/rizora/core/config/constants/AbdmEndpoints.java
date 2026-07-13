package com.rizora.core.config.constants;

/**
 * Paths of the ABDM APIs we call, grouped by the {@link AbdmHost} they live on.
 * <p>
 * Central on purpose. Scattering these across the milestone packages would read more naturally,
 * but ABDM bumps whole API versions at once (v3 -> v4) — and when they do, the change has to be
 * one edit here, not a hunt through 143 modules. That is why each host pins its version in a single
 * constant that every path is built from.
 */
public final class AbdmEndpoints {

    private AbdmEndpoints() {}

    /** Paths served by {@link AbdmHost#GATEWAY}. */
    public static final class Gateway {

        private Gateway() {}

        private static final String V3 = "/api/hiecm/gateway/v3";

        /**
         * ABDM never retired the old gateway. The driving-licence enrolment APIs still run on it and
         * will not take a v3 token, so both versions live here side by side — this is not dead code.
         */
        private static final String V0_5 = "/gateway/v0.5";

        public static final String SESSION_TOKEN = V3 + "/sessions";

        public static final String SESSION_TOKEN_V0_5 = V0_5 + "/sessions";

        /** Points ABDM's callbacks at us. A PATCH — ABDM enforces the verb. */
        public static final String BRIDGE_URL = V3 + "/bridge/url";

        /** The services registered under the bridge the session token belongs to. Nothing to send. */
        public static final String BRIDGE_SERVICES = V3 + "/bridge-services";

        /**
         * ABDM's <strong>signing</strong> keys — the JWK set their JWTs are verified against.
         * <p>
         * <strong>Not {@link Abha#PUBLIC_CERTIFICATE}, however alike the two sound.</strong> That one is
         * the RSA public key we <em>encrypt</em> Aadhaar numbers and OTPs with, on the ABHA host. This one
         * is how you check that a token ABDM handed you is really theirs, on the gateway. Two endpoints
         * with "cert" in the name, two entirely different jobs, and neither will do the other's.
         * <p>
         * Unauthenticated — it is a public discovery document.
         */
        public static final String CERTS = V3 + "/certs";

        /**
         * The OIDC discovery document. Unauthenticated, and the one path in this class that is not shaped
         * like the rest — {@code .well-known} is a convention, not ABDM's naming.
         */
        public static final String OPENID_CONFIGURATION = V3 + "/.well-known/openid-configuration";

        /**
         * One registered service, by its id.
         *
         * @param serviceId ABDM's service id — a facility id such as {@code IN0710000001}
         */
        public static String bridgeServiceByServiceId(String serviceId) {

            return V3 + "/bridge-service/serviceId/" + serviceId;
        }

        /**
         * Scan-and-share lives under its own path, and its own version.
         * <p>
         * <strong>Not {@link #V3}.</strong> Everything else on this host is {@code /api/hiecm/gateway/v3};
         * this is {@code /api/hiecm/patient-share/v3}. Same host, same version number, different segment —
         * so it gets its own constant rather than being built from the gateway's, and ABDM can move one
         * without moving the other.
         */
        private static final String PATIENT_SHARE_V3 = "/api/hiecm/patient-share/v3";

        /**
         * Acknowledges a scanned profile ABDM pushed at us — the second half of scan-and-share, and the
         * only half Rizora makes.
         * <p>
         * The first half is a call <em>from</em> ABDM to the hospital's own bridge URL. It never passes
         * through here.
         */
        public static final String PATIENT_SHARE_ON_SHARE = PATIENT_SHARE_V3 + "/on-share";
    }

    /** Paths served by {@link AbdmHost#FACILITY}. */
    public static final class Facility {

        private Facility() {}

        private static final String V1 = "/v1";

        /**
         * Registers (or updates) a bridge's HIP/HIU services against a facility.
         * <p>
         * <strong>The spelling is ABDM's and it is wrong: {@code Mutiple}, not {@code Multiple}.</strong>
         * Their path, their typo, and correcting it here would produce a 404 for a call that works. It is
         * written down once, in this constant, so that nobody has to decide whether to trust their eyes at
         * a call site.
         */
        public static final String BRIDGES_ADD_UPDATE_SERVICES = V1 + "/bridges/MutipleHRPAddUpdateServices";
    }

    /** Paths served by {@link AbdmHost#ABHA}. */
    public static final class Abha {

        private Abha() {}

        private static final String V3 = "/abha/api/v3";

        public static final String PUBLIC_CERTIFICATE = V3 + "/profile/public/certificate";

        public static final String ENROLLMENT_REQUEST_OTP = V3 + "/enrollment/request/otp";

        public static final String ENROLLMENT_ENROL_BY_AADHAAR = V3 + "/enrollment/enrol/byAadhaar";

        public static final String ENROLLMENT_ENROL_BY_DOCUMENT = V3 + "/enrollment/enrol/byDocument";

        public static final String ENROLLMENT_AUTH_BY_ABDM = V3 + "/enrollment/auth/byAbdm";

        public static final String ENROLLMENT_ADDRESS_SUGGESTION = V3 + "/enrollment/enrol/suggestion";

        public static final String ENROLLMENT_ABHA_ADDRESS = V3 + "/enrollment/enrol/abha-address";

        /**
         * The children enrolled under a parent's ABHA. Identifies the parent by their ABHA token, so
         * there is nothing to send — it is a GET with no parameters at all.
         * <p>
         * Note the path: it is under {@code /enrollment}, not {@code /profile}, even though it reads a
         * profile rather than enrolling anything.
         */
        public static final String ENROLLMENT_PROFILE_CHILDREN = V3 + "/enrollment/profile/children";

        /**
         * Opens a verification. Note this is <em>not</em> {@link #ENROLLMENT_REQUEST_OTP}: enrolment
         * and verification each have their own request-OTP path, and the bodies look near enough
         * identical that sending one to the other's path is an easy and confusing mistake.
         */
        public static final String PROFILE_LOGIN_REQUEST_OTP = V3 + "/profile/login/request/otp";

        /**
         * Looks an ABHA up by its number, before the citizen has proved anything. Opens the password
         * flow, which has no OTP and therefore no transaction to open — this call stands in for that.
         */
        public static final String PROFILE_LOGIN_SEARCH = V3 + "/profile/login/search";

        /**
         * Closes a verification, and answers with the citizen's ABHA token. Distinct from
         * {@link #ENROLLMENT_AUTH_BY_ABDM}, which closes an <em>enrolment</em> — the bodies are similar
         * but not identical, so the paths are worth keeping visibly apart.
         */
        public static final String PROFILE_LOGIN_VERIFY = V3 + "/profile/login/verify";

        /**
         * Names <em>which</em> ABHA a login was for, and only then answers with the citizen's token.
         * <p>
         * Needed because some things a citizen can be identified by are not unique: one mobile number
         * may be registered against several ABHAs. In those flows {@link #PROFILE_LOGIN_VERIFY} returns
         * a transaction token rather than a citizen's token, and this call turns the one into the other.
         */
        public static final String PROFILE_LOGIN_VERIFY_USER = V3 + "/profile/login/verify/user";

        /**
         * The citizen's profile. One path, two verbs: a GET reads it, a PATCH edits it. ABDM enforces
         * the distinction, so the two are not interchangeable however alike they look here.
         */
        public static final String PROFILE_ACCOUNT = V3 + "/profile/account";

        /**
         * Opens a challenge against the citizen's <em>profile</em> — changing the email or mobile on an
         * ABHA that already exists.
         * <p>
         * <strong>This is not {@link #PROFILE_LOGIN_REQUEST_OTP}, and the two are the closest pair of
         * paths in this file.</strong> One word apart, and they take the <em>same body shape</em>:
         * <pre>
         *   /profile/login/request/otp     → proves who a citizen is, so they can log in
         *   /profile/account/request/otp   → proves a citizen owns a contact, so it can be added
         * </pre>
         * Nothing in the body distinguishes them. What does is the scope ({@code abha-profile} rather than
         * {@code abha-login}) and the citizen's {@code X-token}, which the login endpoints do not take at
         * all — because a citizen logging in has no token yet, and one changing their profile must.
         */
        public static final String PROFILE_ACCOUNT_REQUEST_OTP = V3 + "/profile/account/request/otp";

        /**
         * Closes that challenge, and the contact is updated.
         * <p>
         * The near-twin of {@link #PROFILE_LOGIN_VERIFY}, exactly as above — same body, one word of path
         * apart. Sending a profile update to the login path does not fail loudly; it asks ABDM to log
         * somebody in.
         */
        public static final String PROFILE_ACCOUNT_VERIFY = V3 + "/profile/account/verify";

        /**
         * Ends the citizen's session — their ABHA token stops working.
         * <p>
         * A GET that changes state, which is ABDM's choice and not one we pass on: Rizora exposes it as a
         * POST, because a GET with a side effect is a thing proxies and browsers may replay or prefetch,
         * and replaying a logout is at best noise.
         */
        public static final String PROFILE_ACCOUNT_LOGOUT = V3 + "/profile/account/request/logout";

        /**
         * Renews the citizen's ABHA token from their refresh token.
         * <p>
         * <strong>The only ABDM call that takes the {@code R-token} header</strong>, and the only one that
         * wants no {@code X-token} — a refresh is what you reach for once the citizen's token has expired,
         * so requiring it would defeat the endpoint.
         * <p>
         * Note the path: {@code /request/token}, next door to {@code /request/otp} and
         * {@code /request/logout}. Nothing in the name says "refresh".
         */
        public static final String PROFILE_ACCOUNT_REFRESH_TOKEN = V3 + "/profile/account/request/token";

        /** Answers with an image, not JSON. */
        public static final String PROFILE_ABHA_CARD = V3 + "/profile/account/abha-card";

        /** Like the card, this answers with an image rather than JSON. Note ABDM's camelCase path. */
        public static final String PROFILE_QR_CODE = V3 + "/profile/account/qrCode";

        /**
         * Finds the ABHAs registered against a mobile number. Answers with a <em>list</em> — a number may
         * have several — and it is the caller's job to say which one they meant, by index.
         * <p>
         * Not to be confused with {@link #PROFILE_LOGIN_SEARCH}, which looks up one known ABHA number.
         * This searches for unknown ones.
         */
        public static final String PROFILE_ABHA_SEARCH = V3 + "/profile/account/abha/search";

        public static final String PROFILE_EMAIL_VERIFICATION_LINK =
                V3 + "/profile/account/request/emailVerificationLink";

        /**
         * Links an ABHA to a benefit scheme, or takes it off one. <strong>Both, on one path</strong> —
         * the {@code scope} in the body is what says which, and it is the only thing that does.
         * <p>
         * Note ABDM's camelCase, and note the word: {@code linkAndDelink}, not {@code link-and-delink}.
         * The rest of this family is kebab-case.
         */
        public static final String PROFILE_BENEFIT_LINK_DELINK = V3 + "/profile/benefit/linkAndDelink";

        /**
         * Asks what a citizen's standing is against a benefit scheme. The identifier is encrypted in the
         * body, exactly as the link call does it.
         * <p>
         * Not to be confused with {@link #PROFILE_ABHA_SEARCH}, which searches for <em>ABHAs</em> by
         * mobile number. This searches for <em>benefits</em>, and the two even take differently-spelled
         * scopes — {@code search} here, {@code search-abha} there.
         */
        public static final String PROFILE_BENEFIT_SEARCH = V3 + "/profile/benefit/search";

        /**
         * The same question as {@link #PROFILE_BENEFIT_SEARCH}, asked the other way round — and the
         * <strong>only ABDM call in Rizora that puts an identifier in the URL</strong>.
         * <p>
         * A GET, with the ABHA number as a path segment, <em>in plaintext</em>. The POST above encrypts
         * that same number under RSA before sending it. Both are ABDM's, on adjacent paths, for the same
         * value — so no rule can be inferred here, only their samples copied.
         * <p>
         * It is a method rather than a constant because the version still has to be pinned in one place
         * (see the note on this class), and a caller concatenating {@code V3} by hand would defeat that.
         *
         * @param abhaNumber 14 digits, no hyphens — pass it through {@code AbhaNumberFormat.forAbdm}
         *                   first, or ABDM answers "not found" for a citizen who exists
         */
        public static String profileBenefitByAbhaNumber(String abhaNumber) {

            return V3 + "/profile/benefit/abha/" + abhaNumber;
        }

        /**
         * ABDM's PHR endpoints — logging a citizen in by their ABHA <em>address</em> rather than their
         * ABHA number, and reading the record behind it.
         * <p>
         * A separate family, not a variation on the ones above. They live under {@code /phr/web/login},
         * they take their own scope ({@code abha-address-login}) and their own login hint, and the paths
         * do not overlap with the profile ones at any point. Grouped here so that stays visible.
         */
        private static final String PHR = V3 + "/phr/web/login";

        /** Asks which ways a given ABHA address can be proved. Takes the address in <em>plaintext</em>. */
        public static final String PHR_SEARCH_AUTH_METHODS = PHR + "/abha/search";

        public static final String PHR_REQUEST_OTP = PHR + "/abha/request/otp";

        public static final String PHR_VERIFY = PHR + "/abha/verify";

        public static final String PHR_PROFILE = PHR + "/profile/abha-profile";

        /** The PHR card. Answers with an image, like the ABHA card — and note it is "phr-card", not "abha-card". */
        public static final String PHR_CARD = PHR + "/profile/abha/phr-card";

        /**
         * The PHR QR code. Answers with an image, and it is a different endpoint from
         * {@link #PROFILE_QR_CODE} — that one is the ABHA account's, this one is the PHR's, and their
         * paths agree on nothing but the last two words.
         */
        public static final String PHR_QR_CODE = PHR + "/profile/abha/qr-code";
    }
}
