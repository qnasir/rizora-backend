package com.rizora.core.modules.abdm.m1.abhaverification;

/**
 * The one form of an ABHA number that goes to ABDM: 14 digits, no hyphens.
 * <p>
 * We accept both forms from hospitals, because {@code 91-1234-1234-1234} is how the number is printed
 * on a card and it would be a poor API that rejected what people are shown. Everything that leaves us
 * goes through here, so the two forms cannot get different answers for the same citizen.
 * <p>
 * Getting this wrong is quiet. Where the number is encrypted — the OTP flows — ABDM cannot see the
 * format at all: they decrypt something they do not recognise and answer "not found", which points at
 * the citizen rather than at the hyphens. Where it is plaintext — the password flow's search — they can
 * at least see it, which makes that endpoint the cheapest place to confirm this assumption on sandbox.
 */
public final class AbhaNumberFormat {

    private AbhaNumberFormat() {}

    /** The number as ABDM wants it. */
    public static String forAbdm(String abhaNumber) {

        return abhaNumber.replace("-", "");
    }
}
