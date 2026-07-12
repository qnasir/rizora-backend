package com.rizora.core.config.constants;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbdmEndpointsTest {

    @Test
    void sessionTokenEndpointShouldUseGatewayPrefix() {
        assertEquals("/api/hiecm/gateway/v3/sessions", AbdmEndpoints.Gateway.SESSION_TOKEN);
    }

    @Test
    void publicCertificateEndpointShouldUseAbhaPrefix() {
        assertEquals("/abha/api/v3/profile/public/certificate", AbdmEndpoints.Abha.PUBLIC_CERTIFICATE);
    }
}
