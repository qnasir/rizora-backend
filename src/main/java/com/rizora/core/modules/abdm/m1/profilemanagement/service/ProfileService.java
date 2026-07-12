package com.rizora.core.modules.abdm.m1.profilemanagement.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.request.UpdateProfilePhotoRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AbdmProfileGateway abdmProfileGateway;

    /** Reads the citizen's profile. */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmProfileGateway.getProfile(sessionToken, abhaToken);
    }

    /**
     * Changes the photo on the citizen's ABHA. Every field's shape is already settled by the annotations
     * on {@link UpdateProfilePhotoRequest}.
     */
    public JsonNode updatePhoto(String sessionToken, String abhaToken, UpdateProfilePhotoRequest request) {

        return abdmProfileGateway.updatePhoto(sessionToken, abhaToken, request);
    }

    /** Downloads the citizen's ABHA card — an image, not JSON. */
    public AbdmBinaryResponse downloadAbhaCard(String sessionToken, String abhaToken) {

        return abdmProfileGateway.downloadAbhaCard(sessionToken, abhaToken);
    }

    /** Downloads the citizen's ABHA QR code. */
    public AbdmBinaryResponse downloadQrCode(String sessionToken, String abhaToken) {

        return abdmProfileGateway.downloadQrCode(sessionToken, abhaToken);
    }
}
