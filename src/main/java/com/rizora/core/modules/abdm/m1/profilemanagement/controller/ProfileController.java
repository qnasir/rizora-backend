package com.rizora.core.modules.abdm.m1.profilemanagement.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.request.UpdateProfilePhotoRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reading and editing a citizen's ABHA profile.
 * <p>
 * <strong>Every endpoint here needs both tokens.</strong> These act on a citizen's own record, so the
 * session token saying which integrator is asking is not enough — ABDM wants the citizen's ABHA token
 * saying whose profile it is. Get that token by enrolling the citizen or verifying them.
 * <p>
 * Two of these answer with <em>bytes</em> rather than our JSON envelope: the card and the QR code.
 */
@RestController
@RequestMapping("/api/v1/abha/profile")
@RequiredArgsConstructor
public class ProfileController {

    private static final String ABHA_CARD_FILE_NAME = "abha-card.png";
    private static final String QR_CODE_FILE_NAME = "abha-qr-code.png";

    private final ProfileService profileService;

    /** Reads the citizen's ABHA profile. */
    @GetMapping
    public ApiResponse<JsonNode> getProfile(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return ApiResponse.success(profileService.getProfile(sessionToken, abhaToken));
    }

    /**
     * Changes the photo on the citizen's ABHA.
     * <p>
     * <strong>Send the photo as Base64, not encrypted.</strong> ABDM's own sample calls this an
     * "encrypted profile photo", which is misleading — RSA with their key carries at most 470 bytes and
     * a photo is far larger, so encrypting it is not possible, never mind correct. Base64 is what goes
     * on the wire.
     * <p>
     * Only the photo changes. Nothing else on the profile is touched.
     */
    @PatchMapping("/photo")
    public ApiResponse<JsonNode> updatePhoto(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody UpdateProfilePhotoRequest request
    ) {

        return ApiResponse.success(profileService.updatePhoto(sessionToken, abhaToken, request));
    }

    /**
     * Downloads the citizen's ABHA card.
     * <p>
     * Answers with the <strong>image itself</strong>, not our JSON envelope — the bytes ABDM sent,
     * byte for byte, under the content type they sent them with.
     */
    @GetMapping("/abha-card")
    public ResponseEntity<byte[]> downloadAbhaCard(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return asDownload(
                profileService.downloadAbhaCard(sessionToken, abhaToken),
                ABHA_CARD_FILE_NAME
        );
    }

    /**
     * Downloads the citizen's ABHA QR code.
     * <p>
     * Like the card, this answers with ABDM's bytes rather than our envelope, under whatever content type
     * ABDM gave them. We have deliberately not assumed it is an image: if ABDM answers with JSON here,
     * that JSON reaches you untouched.
     */
    @GetMapping("/qr-code")
    public ResponseEntity<byte[]> downloadQrCode(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return asDownload(
                profileService.downloadQrCode(sessionToken, abhaToken),
                QR_CODE_FILE_NAME
        );
    }

    /**
     * ABDM's bytes and ABDM's content type, with a filename attached for the browser.
     * <p>
     * Note {@code .build().toString()} on the disposition: calling {@code toString()} on the builder
     * instead compiles, and writes the builder's identity string into the header. It reaches the caller
     * as {@code ContentDisposition$BuilderImpl@7c5cd8b0} and nothing in the type system objects.
     */
    private ResponseEntity<byte[]> asDownload(AbdmBinaryResponse response, String fileName) {

        return ResponseEntity.ok()
                .contentType(response.contentType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString()
                )
                .body(response.content());
    }
}
