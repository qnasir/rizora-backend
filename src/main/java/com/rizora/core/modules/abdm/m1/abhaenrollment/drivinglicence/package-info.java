/**
 * "ABHA enrolment via Driving Licence" — a sibling of
 * {@link com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar}, not a variant of it.
 * <p>
 * The two flows do not share a gateway: these APIs run on ABDM's older v0.5 gateway and mint their
 * own session token, which the v3 APIs will not accept and which will not accept a v3 token. So the
 * session endpoint here is a real second endpoint, not a duplicate — keeping them apart is what stops
 * a caller handing the wrong token to the wrong flow.
 * <p>
 * Everything genuinely common to both — encryption, ABDM's vocabulary, the session request shape —
 * comes from {@link com.rizora.core.modules.abdm.shared}, never from the aadhaar package.
 */
package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence;
