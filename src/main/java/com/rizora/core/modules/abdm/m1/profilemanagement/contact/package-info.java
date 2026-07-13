/**
 * Changing the email address or mobile number on a citizen's ABHA.
 * <p>
 * ABDM lists these as two flows. They are one: the same two endpoints, the same body, differing in a
 * scope and a login hint — both of which live on {@code ProfileOtpPurpose} at the parent, alongside
 * re-KYC, which runs through the very same gateway.
 * <p>
 * The OTP goes to the contact being <em>added</em>, never to one already on file, and ABDM's own sender
 * delivers it. That is the entire mechanism: a citizen cannot attach a number or an address they cannot
 * receive a code at. (Re-KYC, on the same endpoints, is the exception — UIDAI sends that one, to the
 * Aadhaar-linked phone.)
 * <p>
 * These calls are shaped exactly like a login and are not one. See the gateway.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.contact;
