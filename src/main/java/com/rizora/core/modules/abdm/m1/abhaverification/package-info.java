/**
 * ABHA verification — proving a citizen owns an ABHA that already exists, as opposed to
 * {@code abhaenrollment}, which creates one.
 * <p>
 * The section is organised the way ABDM's own collection is: first by <em>what the citizen is
 * identified by</em> (their ABHA number, their mobile, their Aadhaar), then by <em>how they prove
 * it</em> (an Aadhaar OTP, a mobile OTP, a password, a biometric). One package per box in that grid,
 * so a request maps to a folder without a translation step.
 * <p>
 * What makes this section different from enrolment, and the thing to keep hold of: verification calls
 * ABDM's {@code profile/login/*} endpoints, not the {@code enrollment/*} ones. The bodies look near
 * enough identical — a scope, a loginHint, a loginId, an otpSystem — so the paths are pinned once in
 * {@link com.rizora.core.config.constants.AbdmEndpoints} and never spelled out here.
 * <p>
 * Sibling packages do not import each other, as everywhere else in this codebase; anything two of them
 * need is hoisted to {@code abdm.shared}.
 */
package com.rizora.core.modules.abdm.m1.abhaverification;
