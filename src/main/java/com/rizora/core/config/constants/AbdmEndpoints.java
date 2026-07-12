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

        public static final String PROFILE_ACCOUNT = V3 + "/profile/account";

        /** Answers with an image, not JSON. */
        public static final String PROFILE_ABHA_CARD = V3 + "/profile/account/abha-card";

        public static final String PROFILE_EMAIL_VERIFICATION_LINK =
                V3 + "/profile/account/request/emailVerificationLink";
    }
}
