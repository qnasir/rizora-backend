package com.rizora.core.modules.abdm.m1.profilemanagement.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.abdm.AbdmUpdateProfilePhotoRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.request.UpdateProfilePhotoRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Translates our profile requests into ABDM's. Responses go back to the caller untouched.
 * <p>
 * Every call here needs <strong>both</strong> tokens. That is the character of this whole module: it
 * acts on a citizen's own record, so the session token saying which integrator is asking is not enough —
 * ABDM wants the citizen's token saying whose profile it is. There is no call in profile management that
 * takes the session token alone.
 */
@Component
@RequiredArgsConstructor
public class AbdmProfileGateway {

    private final AbdmClient abdmClient;

    /** Reads the citizen's profile. */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Changes the photo on the citizen's ABHA.
     * <p>
     * <strong>PATCH, on the same path the profile is read from.</strong> Not POST — ABDM enforces the
     * verb, and a POST here does not mean "edit".
     * <p>
     * <strong>Nothing is encrypted.</strong> ABDM's sample calls this an "encrypted profile photo", but
     * RSA-OAEP with their 4096-bit key carries at most 470 bytes and a photo is far larger — encrypting
     * it is not merely wrong, it is impossible. The Base64 goes through as it arrives, the same way the
     * driving-licence enrolment sends its photos.
     */
    public JsonNode updatePhoto(String sessionToken, String abhaToken, UpdateProfilePhotoRequest request) {

        AbdmUpdateProfilePhotoRequest abdmRequest =
                new AbdmUpdateProfilePhotoRequest(request.getProfilePhoto());

        return abdmClient.patch(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Downloads the citizen's ABHA card — an image, not JSON.
     * <p>
     * The bytes are taken as bytes and never decoded to text: running an image through a charset decoder
     * corrupts it silently, and the corruption only shows up when someone tries to open the file.
     */
    public AbdmBinaryResponse downloadAbhaCard(String sessionToken, String abhaToken) {

        return abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ABHA_CARD,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
        );
    }

    /**
     * Downloads the citizen's ABHA QR code.
     * <p>
     * Fetched as bytes for the same reason the card is, and relayed with whatever content type ABDM
     * answered with. That last part is deliberate: we have not pinned this response to an image. If ABDM
     * returns JSON here rather than a picture, the caller gets their JSON verbatim and nothing has to
     * change. Passing the bytes and their type through means we cannot be wrong about which it is.
     */
    public AbdmBinaryResponse downloadQrCode(String sessionToken, String abhaToken) {

        return abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_QR_CODE,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken)
        );
    }
}
