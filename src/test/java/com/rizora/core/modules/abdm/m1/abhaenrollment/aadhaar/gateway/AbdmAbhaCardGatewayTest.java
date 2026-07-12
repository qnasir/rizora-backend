package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The card is the one ABDM response that is not text. The failure this guards against is subtle:
 * pushing image bytes through the JSON path would decode them as UTF-8 and hand back a corrupted
 * PNG that still looks like a successful download.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAbhaCardGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "abha-token";

    /** A real PNG header. Byte 0x89 is exactly what a charset decoder would mangle. */
    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, (byte) 0xFF, (byte) 0xD8, 0x00
    };

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Test
    void shouldReturnTheCardsBytesExactlyAsAbdmSentThem() {

        when(abdmClient.getBinary(any(), any(), any()))
                .thenReturn(new AbdmBinaryResponse(PNG_BYTES, MediaType.IMAGE_PNG));

        AbdmBinaryResponse card = abdmAadhaarEnrollmentGateway
                .downloadAbhaCard(SESSION_TOKEN, ABHA_TOKEN);

        assertArrayEquals(PNG_BYTES, card.content());
        assertEquals(MediaType.IMAGE_PNG, card.contentType());
    }

    /** Both tokens, and the binary path — not the JSON one, which would corrupt the image. */
    @Test
    void shouldFetchTheCardOverTheBinaryPathWithBothTokens() {

        when(abdmClient.getBinary(any(), any(), any()))
                .thenReturn(new AbdmBinaryResponse(PNG_BYTES, MediaType.IMAGE_PNG));

        abdmAadhaarEnrollmentGateway.downloadAbhaCard(SESSION_TOKEN, ABHA_TOKEN);

        verify(abdmClient).getBinary(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ABHA_CARD),
                eq(AbdmTokens.sessionAndAbha(SESSION_TOKEN, ABHA_TOKEN))
        );

        verifyNoInteractions(abdmEncryptionService);
    }
}
