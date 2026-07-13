/**
 * Creating and managing an ABHA for a child.
 * <p>
 * The child never authenticates — they cannot. A newborn has no Aadhaar, no fingerprint and no mobile.
 * ABDM authenticates the <em>parent</em>, by their ABHA token, and the child is created underneath them
 * on the parent's consent. {@code authMethods: ["child"]} sits in a field named for credentials and
 * carries none.
 * <p>
 * <strong>Three calls, and they do not agree on who the citizen is.</strong> Listing and creating
 * identify the parent, by their token. Updating identifies the child, by an ABHA number in the body, and
 * sends no citizen token at all — not the parent's, not the child's. Reading the three together is the
 * only way that stops looking like a bug.
 * <p>
 * Two shapes for one date, too: creating a child takes {@code dayOfBirth}, {@code monthOfBirth} and
 * {@code yearOfBirth}; updating the same child takes a single {@code dob}. Both are ABDM's, and we copy
 * each rather than inventing a common form they would reject.
 * <p>
 * Nothing in this module is encrypted. There is no Aadhaar in it, and no secret of any kind.
 */
package com.rizora.core.modules.abdm.m1.benefit.childabha;
