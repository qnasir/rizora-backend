/**
 * Ending a citizen's ABHA — switching it off, or destroying it.
 * <p>
 * One package for both, because ABDM sends one request for both. Deactivate and delete share the two
 * endpoints, the body, the {@code reasons} array, the one-field password block, the login hint, the OTP
 * systems and the tokens. <strong>They differ in a single word of scope</strong>, and in whether the
 * citizen can ever come back:
 * <pre>
 *   {"scope": ["abha-profile", "de-activate"], ...}   reversible
 *   {"scope": ["abha-profile", "delete"],      ...}   not
 * </pre>
 * <p>
 * <strong>Three scopes on this endpoint are one word apart and none of them fails.</strong> Set the two
 * above beside a re-KYC and the request is identical in every other field — same path, same
 * {@code loginHint: "abha-number"}, same {@code otpSystem}, the same six digits on the same phone:
 * <pre>
 *   re-kyc      → refresh the citizen's KYC
 *   de-activate → switch their ABHA off
 *   delete      → destroy it
 * </pre>
 * ABDM answers 200 to all three. So the scope word is never assembled from anything a caller sends: it
 * comes from {@code AccountClosureAction}, which comes from the URL. A typo in a JSON value cannot turn a
 * deactivation into a deletion; a typo in a path is a 404. Same reasoning as benefit link and de-link, and
 * for a heavier reason.
 * <p>
 * Two shapes appear here and nowhere else: ABDM's {@code reasons} array, a third top-level field on a
 * verify body; and a {@code password} block holding one field, which is the <em>third</em> incompatible
 * shape they give a block of that name — the login body proves a password, the change body replaces one,
 * and this one ends an account with it. All three send {@code authMethods: ["password"]}.
 * <p>
 * The request half of the OTP route is not in this package. Sending a code is harmless, so it runs through
 * the shared account-OTP gateway like every other challenge; only the calls that actually act are here.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.closure;
