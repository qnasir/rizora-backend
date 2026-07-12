package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm;

/**
 * ABDM's body for {@code POST /enrollment/enrol/abha-address}, exactly as they define it.
 *
 * @param txnId       the enrolment in progress
 * @param abhaAddress the address the citizen chose
 * @param preferred   1 or 0 — ABDM spells this flag as an integer, so we encode it here and let
 *                    callers deal in a boolean
 */
public record AbdmAbhaAddressRequest(String txnId, String abhaAddress, int preferred) {

    private static final int PREFERRED = 1;
    private static final int NOT_PREFERRED = 0;

    public static AbdmAbhaAddressRequest of(String txnId, String abhaAddress, boolean preferred) {
        return new AbdmAbhaAddressRequest(txnId, abhaAddress, preferred ? PREFERRED : NOT_PREFERRED);
    }
}
