package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.controller;

import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbdmClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Drives the card endpoint through the real web layer, because the parts that can break here are
 * not in the gateway: the response headers, and the fact that this is the one endpoint answering
 * with bytes rather than our JSON envelope.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class AbhaCardDownloadTest {

    private static final String URL = "/api/v1/abha/enrollment/aadhaar/abha-card";

    /** Byte 0x89 leads a real PNG, and is exactly what a charset decoder would mangle. */
    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, (byte) 0xFF, (byte) 0xD8
    };

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AbdmClient abdmClient;

    @Test
    void shouldServeTheCardAsADownloadableImageWithItsBytesIntact() throws Exception {

        when(abdmClient.getBinary(any(), any(), any()))
                .thenReturn(new AbdmBinaryResponse(PNG_BYTES, MediaType.IMAGE_PNG));

        mockMvc.perform(get(URL)
                        .header("X-ABDM-Session-Token", "session-token")
                        .header("X-ABHA-Token", "abha-token"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                // Not merely "present": a builder stringified by mistake would still be a value here.
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"abha-card.png\""))
                .andExpect(content().bytes(PNG_BYTES));
    }

    /** The envelope still applies to failures, even on the one endpoint that succeeds with bytes. */
    @Test
    void shouldStillAnswerAMissingAbhaTokenWithTheJsonEnvelope() throws Exception {

        mockMvc.perform(get(URL).header("X-ABDM-Session-Token", "session-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details['X-ABHA-Token']").exists());
    }
}
