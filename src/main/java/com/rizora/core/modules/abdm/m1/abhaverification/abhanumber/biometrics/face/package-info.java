/**
 * Verifying a citizen by their ABHA number and a face capture.
 * <p>
 * Structurally an OTP flow with the code replaced by a capture: the same two ABDM endpoints, opened the
 * same way, closed under the same scope. It sits on
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod} for that
 * reason, where the password flow could not.
 * <p>
 * Two things read strangely here and both are correct:
 * <ul>
 *   <li>The opening call declares {@code otpSystem: "aadhaar"} and sends <strong>no OTP to anyone</strong>.
 *       ABDM's endpoint is {@code request/otp} whatever the proof turns out to be; here it only opens a
 *       transaction and returns a {@code txnId} for the capture to quote.</li>
 *   <li>The scope is {@code aadhaar-face-verify} — named for <em>Aadhaar</em>, not the ABHA, because the
 *       face is matched against UIDAI's record rather than anything ABDM holds.</li>
 * </ul>
 * And one thing that is a genuine trap: <strong>the PID field is {@code faceAuthPid}</strong>. The
 * enrolment's face endpoint takes the identical capture under the name {@code rdPidData}. Same device,
 * same bytes, two names, and only the flow decides which is right — see
 * {@link com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest.Face}.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face;
