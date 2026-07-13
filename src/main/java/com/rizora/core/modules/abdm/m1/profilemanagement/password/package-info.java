/**
 * Setting or changing the password on a citizen's ABHA.
 * <p>
 * Two routes to one outcome. With the old password it is a single call, authorised by the old password
 * itself. Without it, it is the ordinary account-OTP dance run under a password purpose — and that half
 * needed no new gateway at all, only two constants on {@code ProfileOtpPurpose}.
 * <p>
 * <strong>Three things here are not what they look like.</strong>
 * <ul>
 *   <li><strong>The new password rides in {@code loginId}.</strong> On the OTP route ABDM carries it in
 *       the field that everywhere else names the citizen — a secret being set, in the slot reserved for
 *       identity. The verify step then carries only the code. See {@code AbdmLoginHint.PASSWORD}.</li>
 *   <li><strong>{@code authMethods: ["password"]} means two opposite things.</strong> On
 *       {@code /profile/login/verify} it proves a password so the citizen can log in; on
 *       {@code /profile/account/verify} it replaces one. Same field, same value, same-named block — and
 *       only the scope ({@code password-verify} against {@code change-password}) says which.</li>
 *   <li><strong>Two OTP channels, one flow.</strong> UIDAI or ABDM may send the code, and the citizen
 *       chooses. It is the plainest proof that {@code otpSystem} was never derivable from anything else in
 *       the request.</li>
 * </ul>
 * <p>
 * Every password is RSA-encrypted before it leaves us, and none is ever logged.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.password;
