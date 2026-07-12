/**
 * Verifying a citizen by their ABHA number and a fingerprint.
 * <p>
 * The same flow as the face login beside it, and deliberately the same code — only the names ABDM uses
 * differ, and every one of them differs in its own way:
 * <ul>
 *   <li>scope {@code aadhaar-bio-verify}, where the face's is {@code aadhaar-face-verify}</li>
 *   <li>auth method {@code bio}, where the face's is {@code face} — ABDM names a fingerprint after the
 *       <em>mechanism</em> and the other biometrics after the <em>trait</em></li>
 *   <li>PID field {@code fingerPrintAuthPid}, which happens to match the enrolment's fingerprint field.
 *       The face's does not: enrolment calls it {@code rdPidData} and login calls it
 *       {@code faceAuthPid}.</li>
 * </ul>
 * There is no rule to derive from that, which is the point of writing it down. Each field name is
 * whatever ABDM decided it was, and the records enforce them so nothing here has to remember.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint;
