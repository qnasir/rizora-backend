package com.rizora.core.modules.abdm.m1.benefit.profileupdate.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.abdm.AbdmBenefitProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.request.BenefitProfileUpdateRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * This call and the child update are the same ABDM path, the same verb, and — per ABDM's own samples —
 * <strong>different benefit headers</strong>. That contradiction is the thing most likely to be "tidied"
 * into a bug by someone who notices the duplication and unifies it, so it is pinned here from both sides:
 * this test asserts the underscore, and the child gateway's test asserts the hyphen.
 */
@ExtendWith(MockitoExtension.class)
class AbdmBenefitProfileUpdateGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String ABHA_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_PLAIN = "91123412341234";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmBenefitProfileUpdateGateway abdmBenefitProfileUpdateGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    /**
     * <strong>The underscored header, on the same path where the child update sends the hyphenated one.</strong>
     * <p>
     * ABDM's collection contradicts itself here, and we copy each sample as written rather than pick a
     * winner. Unifying the two would silently send no scheme at all on one of them — the header would not
     * arrive, and nothing would say so.
     */
    @Test
    void shouldSendTheUnderscoredBenefitHeaderExactlyAsAbdmsSampleForThisCallDoes() {

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request());

        verify(abdmClient).patch(any(), any(), any(), any(), headersCaptor.capture(), any());

        Map<String, String> headers = headersCaptor.getValue();

        assertEquals(Map.of("BENEFIT_NAME", BENEFIT_NAME), headers);
        assertFalse(
                headers.containsKey("Benefit-Name"),
                "that is the child update's header, on this very same ABDM path — see AbdmHeaders"
        );
    }

    /** The ABHA number names the citizen, so no citizen token is sent — as on the child update. */
    @Test
    void shouldSendNoCitizenTokenBecauseTheBodyNamesTheCitizen() {

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request());

        verify(abdmClient).patch(any(), any(), any(), tokensCaptor.capture(), any(), any());

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
        assertFalse(tokens.hasAbhaToken(), "the abhaNumber in the body is the identification");
        assertFalse(tokens.hasTransactionToken());
    }

    /** Plaintext, hyphens stripped — ABDM's sample sends it unencrypted. */
    @Test
    void shouldSendTheAbhaNumberInPlaintextWithHyphensStripped() {

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request());

        assertEquals(ABHA_PLAIN, capturedBody().abhaNumber());
    }

    /**
     * {@code accountStatus} is relayed exactly as given. We know one valid value and refuse to build an
     * allow-list from one sighting — so a status we have never seen reaches ABDM untouched, and ABDM
     * decides.
     */
    @Test
    void shouldRelayWhateverAccountStatusTheCallerSent() {

        BenefitProfileUpdateRequest request = request();
        request.setAccountStatus("SOME_STATUS_WE_HAVE_NEVER_SEEN");

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request);

        assertEquals("SOME_STATUS_WE_HAVE_NEVER_SEEN", capturedBody().accountStatus());
    }

    /** An absent optional is omitted from the JSON, not sent as a null that might blank a live field. */
    @Test
    void shouldOmitAnAbsentMobileRatherThanSendItAsNull() throws Exception {

        BenefitProfileUpdateRequest request = request();
        request.setMobile(null);
        request.setProfilePhoto(null);

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request);

        JsonNode body = objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));

        assertFalse(body.has("mobile"), "an absent field must not reach ABDM at all: " + body);
        assertFalse(body.has("profilePhoto"), body.toString());
    }

    /** A PATCH, like ABDM's. A POST to their path is rejected. */
    @Test
    void shouldPatchAbdmsProfileAccountPath() {

        abdmBenefitProfileUpdateGateway.updateProfile(SESSION_TOKEN, request());

        verify(abdmClient).patch(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT),
                any(),
                any(),
                any(),
                eq(JsonNode.class)
        );
        verify(abdmClient, never()).post(any(), any(), any(), any(), any(), any());
    }

    private AbdmBenefitProfileUpdateRequest capturedBody() {

        verify(abdmClient).patch(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        return (AbdmBenefitProfileUpdateRequest) abdmRequestCaptor.getValue();
    }

    private BenefitProfileUpdateRequest request() {

        BenefitProfileUpdateRequest request = new BenefitProfileUpdateRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setAbhaNumber(ABHA_HYPHENATED);
        request.setMobile("9876543210");
        request.setAccountStatus("ACTIVE");
        request.setProfilePhoto("");

        return request;
    }
}
