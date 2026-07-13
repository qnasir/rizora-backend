/**
 * Updating a citizen's ABHA profile against a benefit scheme.
 * <p>
 * One call, and it is the <strong>third</strong> distinct body Rizora sends to {@code PATCH
 * /profile/account}. The profile-management module patches a photo there; the child module patches a
 * child's name and date of birth there; this patches a mobile and an account status. Same URL, same verb,
 * three unrelated field sets — and, between this one and the child's, two <em>different benefit
 * headers</em>: {@code BENEFIT_NAME} here, {@code Benefit-Name} there, exactly as ABDM's samples have
 * them. Their collection contradicts itself on that path and we copy rather than guess.
 * <p>
 * The citizen is named by an ABHA number in the body, so no citizen token is sent. Nothing is encrypted.
 * <p>
 * <strong>It can set {@code accountStatus}</strong>, which makes it the second endpoint in the benefit
 * APIs — after de-link — that can do real harm to a real person and answer 200 while doing it.
 */
package com.rizora.core.modules.abdm.m1.benefit.profileupdate;
