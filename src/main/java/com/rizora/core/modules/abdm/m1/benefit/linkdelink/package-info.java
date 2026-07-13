/**
 * Linking an ABHA to a benefit scheme, and de-linking it.
 * <p>
 * ABDM serves both on one path — {@code /profile/benefit/linkAndDelink} — and distinguishes them by a
 * {@code scope} of {@code link} or {@code de-link}. That is the only difference between the two requests,
 * and de-linking a citizen from their benefits is not a thing to do by accident, so Rizora splits them
 * into two endpoints and keeps the choice out of the body.
 * <p>
 * The citizen can be named three ways on either call: by their own ABHA token, by their ABHA number, or
 * by the UID from an Aadhaar offline e-KYC XML. Three identifiers times two actions is six ABDM bodies,
 * assembled in the gateway from one enum apiece.
 * <p>
 * This is also the first module to send ABDM a header that carries no token — {@code BENEFIT_NAME}, the
 * scheme. Hospitals send it to us as an ordinary body field, because that is what it is.
 */
package com.rizora.core.modules.abdm.m1.benefit.linkdelink;
