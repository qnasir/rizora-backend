package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.abdm;

/**
 * ABDM's body for {@code POST /api/hiecm/patient-share/v3/on-share}.
 * <p>
 * Six values in three nested objects, and the nesting carries no information — {@code acknowledgement},
 * {@code profile} and {@code response} exist to group fields, not to distinguish them. So hospitals send us
 * six flat fields and this record does the wrapping.
 *
 * @param response the {@code requestId} here is ABDM's own, read from the {@code REQUEST-ID} header of the
 *                 callback being answered. It is the only requestId in this codebase that we do not
 *                 generate.
 */
public record AbdmOnShareRequest(Acknowledgement acknowledgement, Response response) {

    public static AbdmOnShareRequest of(
            String status,
            String abhaAddress,
            String context,
            String tokenNumber,
            String expiry,
            String requestId
    ) {

        return new AbdmOnShareRequest(
                new Acknowledgement(
                        status,
                        abhaAddress,
                        new Profile(context, tokenNumber, expiry)
                ),
                new Response(requestId)
        );
    }

    public record Acknowledgement(String status, String abhaAddress, Profile profile) {
    }

    /** The token the patient was given, and how long it lasts. */
    public record Profile(String context, String tokenNumber, String expiry) {
    }

    /** @param requestId ABDM's, from the callback's header — not one we made */
    public record Response(String requestId) {
    }
}
