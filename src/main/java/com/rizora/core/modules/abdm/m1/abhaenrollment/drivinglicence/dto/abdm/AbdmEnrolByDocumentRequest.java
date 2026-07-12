package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmConsent;

/**
 * ABDM's body for {@code POST /enrollment/enrol/byDocument}, exactly as they define it.
 * <p>
 * Nothing here is encrypted — unlike the Aadhaar flow, the licence number and the citizen's details
 * go over in plaintext. Optional fields are omitted rather than sent as null.
 *
 * @param frontSidePhoto base64-encoded image of the licence
 * @param backSidePhoto  base64-encoded image of the reverse, when there is one
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AbdmEnrolByDocumentRequest(
        String txnId,
        String documentType,
        String documentId,
        String firstName,
        String middleName,
        String lastName,
        String dob,
        String gender,
        String frontSidePhoto,
        String backSidePhoto,
        String address,
        String state,
        String district,
        String pinCode,
        AbdmConsent consent
) {
}
