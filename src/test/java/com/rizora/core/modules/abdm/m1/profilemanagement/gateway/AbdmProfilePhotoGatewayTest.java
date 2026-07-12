package com.rizora.core.modules.abdm.m1.profilemanagement.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.abdm.AbdmUpdateProfilePhotoRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.dto.request.UpdateProfilePhotoRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The photo change is the one call in this module that sends anything, and two things about it are easy
 * to get wrong: it is a <strong>PATCH</strong> on the same path a GET reads the profile from, and the
 * photo is <strong>not encrypted</strong>.
 * <p>
 * That second one is not a judgement call. RSA-OAEP with ABDM's 4096-bit key carries at most 470 bytes
 * of plaintext; a photo is orders of magnitude larger, and ABDM's spec has no chunking. Encrypting it is
 * impossible, not merely wrong — which is why the naming in their sample ("encrypted profile photo") is
 * worth a test rather than a comment.
 */
@ExtendWith(MockitoExtension.class)
class AbdmProfilePhotoGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "abha-token";

    /** Stands in for a real photo: far past anything RSA could carry. */
    private static final String BASE64_PHOTO = "/9j/4AAQSkZJRgABAQ".repeat(500);

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmProfileGateway abdmProfileGateway;

    @Captor
    private ArgumentCaptor<AbdmUpdateProfilePhotoRequest> abdmRequestCaptor;

    /** PATCH, not POST. ABDM enforces the verb, and the path is the same one a GET reads. */
    @Test
    void shouldPatchTheProfileRatherThanPostToIt() {

        abdmProfileGateway.updatePhoto(SESSION_TOKEN, ABHA_TOKEN, request());

        verify(abdmClient).patch(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT),
                any(),
                eq(AbdmTokens.sessionAndAbha(SESSION_TOKEN, ABHA_TOKEN)),
                eq(JsonNode.class)
        );

        verify(abdmClient, never()).post(any(), any(), any(), any(), any());
    }

    /**
     * The photo goes out exactly as it came in. Encrypting it would not merely be wrong — with a photo
     * this size, RSA cannot do it at all, and the call would fail rather than misbehave.
     */
    @Test
    void shouldSendThePhotoAsBase64AndNotAsCiphertext() {

        abdmProfileGateway.updatePhoto(SESSION_TOKEN, ABHA_TOKEN, request());

        verify(abdmClient).patch(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmUpdateProfilePhotoRequest sent = abdmRequestCaptor.getValue();

        assertEquals(BASE64_PHOTO, sent.profilePhoto());
        assertTrue(
                sent.profilePhoto().length() > 470,
                "the fixture must exceed what RSA-OAEP could carry, or this test proves nothing"
        );
    }

    /** Both tokens, as everywhere in this module: it touches a citizen's own record. */
    @Test
    void shouldSendBothTokensBecauseItTouchesACitizensRecord() {

        ArgumentCaptor<AbdmTokens> tokensCaptor = ArgumentCaptor.forClass(AbdmTokens.class);

        abdmProfileGateway.updatePhoto(SESSION_TOKEN, ABHA_TOKEN, request());

        verify(abdmClient).patch(any(), any(), any(), tokensCaptor.capture(), any());

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
        assertEquals(ABHA_TOKEN, tokens.abhaToken());
        assertTrue(tokens.hasAbhaToken(), "ABDM will not edit a profile on the session token alone");
    }

    @Test
    void shouldSerialiseTheBodyAsAbdmNamesIt() throws Exception {

        abdmProfileGateway.updatePhoto(SESSION_TOKEN, ABHA_TOKEN, request());

        verify(abdmClient).patch(any(), any(), abdmRequestCaptor.capture(), any(), any());

        String json = new ObjectMapper().writeValueAsString(abdmRequestCaptor.getValue());

        assertTrue(json.startsWith("{\"profilePhoto\":"), "unexpected body: " + json.substring(0, 40));
    }

    /**
     * The QR code is fetched as bytes, like the card. If ABDM answers with JSON rather than an image,
     * that JSON reaches the caller verbatim — we have not pinned the type.
     */
    @Test
    void shouldFetchTheQrCodeAsBytesUnderAbdmsOwnContentType() {

        AbdmBinaryResponse qr = new AbdmBinaryResponse(new byte[]{1, 2, 3}, MediaType.IMAGE_PNG);

        when(abdmClient.getBinary(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_QR_CODE,
                AbdmTokens.sessionAndAbha(SESSION_TOKEN, ABHA_TOKEN)
        )).thenReturn(qr);

        AbdmBinaryResponse result = abdmProfileGateway.downloadQrCode(SESSION_TOKEN, ABHA_TOKEN);

        assertEquals(qr, result);
        assertEquals(MediaType.IMAGE_PNG, result.contentType());
    }

    private UpdateProfilePhotoRequest request() {

        UpdateProfilePhotoRequest request = new UpdateProfilePhotoRequest();
        request.setProfilePhoto(BASE64_PHOTO);

        return request;
    }
}
