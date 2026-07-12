/**
 * ABDM Milestone 1 — ABHA creation and enrolment.
 * <p>
 * One sub-package per section of ABDM's M1 Postman collection:
 * <ul>
 *   <li>{@code sessionandcert} — "ABDM Session and cert API"</li>
 *   <li>{@code abhaenrollment.aadhaar} — "ABHA enrolment via Aadhaar"</li>
 * </ul>
 * {@code abhaenrollment} is deliberately one level above {@code aadhaar}: M1 enrols by driving
 * licence too, and that becomes a sibling here rather than a near-duplicate of this whole tree.
 * <p>
 * May depend on {@link com.rizora.core.modules.abdm.shared}. Must never depend on another milestone.
 */
package com.rizora.core.modules.abdm.m1;
