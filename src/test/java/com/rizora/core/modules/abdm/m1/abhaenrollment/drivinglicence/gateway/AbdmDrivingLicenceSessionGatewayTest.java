package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSessionTokenRequest;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * The driving-licence flow runs on ABDM's old gateway and mints its own token there. Sending this
 * to the v3 session path would still return a token — a working one, for the wrong gateway — which
 * would then fail further downstream with nothing pointing back here. Hence the explicit assertion
 * on the path.
 */
@ExtendWith(MockitoExtension.class)
class AbdmDrivingLicenceSessionGatewayTest {

    private static final String CLIENT_ID = "client-id";
    private static final String CLIENT_SECRET = "client-secret";

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmDrivingLicenceEnrollmentGateway abdmDrivingLicenceEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmSessionTokenRequest> abdmRequestCaptor;

    @Test
    void shouldMintTheTokenOnTheOldGatewayNotTheV3One() {

        abdmDrivingLicenceEnrollmentGateway.generateSessionToken(request());

        verify(abdmClient).post(
                eq(AbdmHost.GATEWAY),
                eq(AbdmEndpoints.Gateway.SESSION_TOKEN_V0_5),
                any(),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Gateway.SESSION_TOKEN,
                AbdmEndpoints.Gateway.SESSION_TOKEN_V0_5,
                "the two session APIs must not resolve to the same path"
        );
    }

    @Test
    void shouldFillInTheGrantTypeSoTheCallerNeverSendsIt() {

        abdmDrivingLicenceEnrollmentGateway.generateSessionToken(request());

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any());

        AbdmSessionTokenRequest sent = abdmRequestCaptor.getValue();

        assertEquals(CLIENT_ID, sent.getClientId());
        assertEquals(CLIENT_SECRET, sent.getClientSecret());
        assertEquals("client_credentials", sent.getGrantType());
    }

    private SessionTokenRequest request() {

        SessionTokenRequest request = new SessionTokenRequest();
        request.setClientId(CLIENT_ID);
        request.setClientSecret(CLIENT_SECRET);

        return request;
    }
}
