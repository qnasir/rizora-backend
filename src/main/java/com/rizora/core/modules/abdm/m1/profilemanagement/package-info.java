/**
 * Reading and editing a citizen's ABHA profile.
 * <p>
 * The first module here that is not a <em>flow</em>. Enrolment and verification are sequences with a
 * beginning and an end; these are four independent calls on a record that already exists, in any order,
 * any number of times. What ties them together is the token they need rather than the steps they follow.
 * <p>
 * <strong>Every call needs both tokens</strong> — the session token saying which integrator is asking,
 * and the citizen's ABHA token saying whose profile is being touched. There is no call in this module
 * that takes the session token alone, which is exactly what makes it profile management: the citizen has
 * to have already proved who they are, by enrolling or by verifying.
 * <p>
 * Two things here are worth knowing before writing against them:
 * <ul>
 *   <li><strong>The photo is not encrypted, and cannot be.</strong> ABDM's sample names the field an
 *       "encrypted profile photo", but RSA-OAEP with their 4096-bit key carries at most 470 bytes of
 *       plaintext and a photo is orders of magnitude larger. There is no chunking in their spec. It is
 *       Base64, and it goes as Base64 — as the driving-licence enrolment's photos already do.</li>
 *   <li><strong>The edit is a PATCH</strong>, on the same path the profile is read from with a GET.
 *       ABDM enforces the verb.</li>
 * </ul>
 * The card and the QR code answer with bytes rather than the JSON envelope, and are relayed under
 * whatever content type ABDM used — we have not assumed either is an image.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement;
