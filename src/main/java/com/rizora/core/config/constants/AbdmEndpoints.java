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
