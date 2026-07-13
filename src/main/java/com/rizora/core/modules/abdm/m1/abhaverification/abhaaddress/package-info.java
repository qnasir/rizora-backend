/**
 * Verifying a citizen by their ABHA <strong>address</strong> — their {@code someone@sbx} handle.
 * <p>
 * <strong>A separate family of ABDM endpoints, not a variation on the ones above.</strong> Everything in
 * {@code abhaverification} talks to {@code /profile/login/...}; this talks to {@code /phr/web/login/...},
 * ABDM's personal-health-record surface. The distinction is easy to lose because the request bodies are
 * the same five fields, and that is exactly what makes it dangerous: an OTP sent under the wrong scope,
 * to the wrong path, is rejected in a way that names neither.
 * <p>
 * What is genuinely new here:
 * <ul>
 *   <li>the scope is {@code abha-address-login}, not {@code abha-login};</li>
 *   <li>the login hint is {@code abha-address} — a handle, not a number or an Aadhaar;</li>
 *   <li>a <strong>search</strong> step comes first, asking which methods this particular address supports.
 *       What is available depends on what the citizen has linked to it;</li>
 *   <li>the profile and card at the end are the <em>PHR's</em>, not the ABHA account's — different
 *       endpoints from {@code /api/v1/abha/profile} and its card, and different content.</li>
 * </ul>
 * One value is sent two ways, on purpose: the search takes the address in <strong>plaintext</strong> and
 * the request-OTP takes it <strong>encrypted</strong>. Asking how an address could be proved is not a
 * secret; beginning to prove it is.
 * <p>
 * ABDM offers five auth methods here, all on these same endpoints and differing only in scope and OTP
 * system. Two are specified so far — see
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod} — and the
 * three biometrics are each one constant, and nothing else.
 * <p>
 * A sibling of {@code abhanumber}, {@code mobile} and {@code aadhaar}: those verify a citizen by what
 * <em>identifies</em> the account, this by the handle they log in with. Siblings do not import each
 * other; anything two of them need is hoisted to the parent.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress;
