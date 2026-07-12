package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm.AbdmEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The first call that carries both tokens. The one thing that must not happen is the two being
 * swapped — ABDM would see the citizen's token as the integrator's and reject the call — so the
 * pair is asserted explicitly rather than just checked for presence.
 */
@ExtendWith(MockitoExtension.class)
class AbdmEmailVerificationLinkGatewayTest {

    private static final String EMAIL = "citizen@example.com";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "abha-token";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmEmailVerificationLinkRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheEmailEncryptedAndNeverInPlaintext() {

        abdmAadhaarEnrollmentGateway.sendEmailVerificationLink(SESSION_TOKEN, ABHA_TOKEN, request());

        AbdmEmailVerificationLinkRequest sent = captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(EMAIL, sent.loginId());
    }

    @Test
    void shouldScopeTheCallToTheProfileNotTheEnrolment() {

        abdmAadhaarEnrollmentGateway.sendEmailVerificationLink(SESSION_TOKEN, ABHA_TOKEN, request());

        AbdmEmailVerificationLinkRequest sent = captureAbdmRequest();

        assertEquals(List.of("abha-profile", "email-link-verify"), sent.scope());
        assertEquals("email", sent.loginHint());
        assertEquals("abdm", sent.otpSystem());
    }

    /**
     * Both tokens, each in its own slot. Swapping them is the failure this guards: ABDM would be
     * told the citizen's token identifies the integrator, and reject the call.
     */
    @Test
    void shouldSendBothTheIntegratorsTokenAndTheCitizensWithoutConfusingThem() {

        abdmAadhaarEnrollmentGateway.sendEmailVerificationLink(SESSION_TOKEN, ABHA_TOKEN, request());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_EMAIL_VERIFICATION_LINK),
                any(),
                eq(AbdmTokens.sessionAndAbha(SESSION_TOKEN, ABHA_TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmEmailVerificationLinkRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private SendEmailVerificationLinkRequest request() {

        SendEmailVerificationLinkRequest request = new SendEmailVerificationLinkRequest();
        request.setEmail(EMAIL);

        return request;
    }
}
