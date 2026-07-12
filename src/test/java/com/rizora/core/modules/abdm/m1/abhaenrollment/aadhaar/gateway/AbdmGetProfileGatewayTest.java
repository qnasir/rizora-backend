package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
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

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Reading a citizen's profile needs both tokens. Sending only ours would have ABDM ask "whose
 * profile?" — and sending the citizen's where ours belongs would have them ask "who are you?".
 * The pair is asserted rather than merely checked for presence.
 */
@ExtendWith(MockitoExtension.class)
class AbdmGetProfileGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "abha-token";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Test
    void shouldGetTheProfileWithBothTokensAndNoBody() {

        abdmAadhaarEnrollmentGateway.getProfile(SESSION_TOKEN, ABHA_TOKEN);

        verify(abdmClient).get(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT),
                eq(AbdmTokens.sessionAndAbha(SESSION_TOKEN, ABHA_TOKEN)),
                eq(JsonNode.class)
        );
    }

    /** Nothing sensitive goes out, so there is no reason to reach for the encryption key. */
    @Test
    void shouldNotReachForTheEncryptionKey() {

        abdmAadhaarEnrollmentGateway.getProfile(SESSION_TOKEN, ABHA_TOKEN);

        verifyNoInteractions(abdmEncryptionService);
    }
}
