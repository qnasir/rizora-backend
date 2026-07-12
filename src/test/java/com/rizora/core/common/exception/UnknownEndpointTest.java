package com.rizora.core.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A mistyped URL and a wrong verb must not read as a Rizora outage.
 * <p>
 * Both used to fall through to the catch-all and come back as 500s, which is the most expensive kind of
 * wrong answer we can give a hospital: it sends them to us to debug their own typo. Found when the
 * profile endpoints moved and the old path answered 500 rather than 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class UnknownEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldAnswer404ForAPathWeDoNotServe() throws Exception {

        mockMvc.perform(get("/api/v1/abha/no-such-endpoint")
                        .header("X-ABDM-Session-Token", "session-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    /** The endpoints that moved to /api/v1/abha/profile. A 500 here would be a lie. */
    @Test
    void shouldAnswer404ForTheProfileEndpointsOldEnrolmentPath() throws Exception {

        mockMvc.perform(get("/api/v1/abha/enrollment/aadhaar/profile")
                        .header("X-ABDM-Session-Token", "session-token")
                        .header("X-ABHA-Token", "abha-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    /**
     * The photo change is a PATCH. A caller who POSTs to it has the right path and the wrong verb, and
     * deserves to be told which — not a 404, and certainly not a 500.
     */
    @Test
    void shouldAnswer405WhenTheEndpointExistsButTheVerbIsWrong() throws Exception {

        mockMvc.perform(post("/api/v1/abha/profile/photo")
                        .contentType("application/json")
                        .content("{\"profilePhoto\":\"abc\"}")
                        .header("X-ABDM-Session-Token", "session-token")
                        .header("X-ABHA-Token", "abha-token"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
    }
}
