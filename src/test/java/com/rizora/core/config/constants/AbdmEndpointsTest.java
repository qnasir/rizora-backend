package com.rizora.core.config.constants;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbdmEndpointsTest {

    @Test
    void sessionTokenEndpointShouldUseAbdmApiPrefix() {
        assertEquals("/api/hiecm/gateway/v3/sessions", AbdmEndpoints.SESSION_TOKEN);
    }
}
