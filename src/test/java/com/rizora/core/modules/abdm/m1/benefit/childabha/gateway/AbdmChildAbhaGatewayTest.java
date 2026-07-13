package com.rizora.core.modules.abdm.m1.benefit.childabha.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.abdm.AbdmChildProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.CreateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.UpdateChildAbhaRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The child calls disagree about who the citizen is, and that disagreement is the thing worth testing.
 * Listing and creating name the <em>parent</em> by their token; updating names the <em>child</em> by an
 * ABHA number and sends no citizen token at all. Any of the three "corrected" to match the others would
 * still compile, and two of them would still return 200 — against the wrong person.
 */
@ExtendWith(MockitoExtension.class)
class AbdmChildAbhaGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String PARENT_TOKEN = "parent-abha-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String CHILD_ABHA_HYPHENATED = "91-1234-1234-1234";
    private static final String CHILD_ABHA_PLAIN = "91123412341234";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    /**
     * Declared, and deliberately never used. Nothing in this module is encrypted — there is no Aadhaar
     * anywhere in it — and the tests below prove the collaborator is never reached.
     */
    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmChildAbhaGateway abdmChildAbhaGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    /** Listing children asks about the parent, so it is the parent's token that goes. */
    @Test
    void shouldIdentifyTheParentByTheirTokenWhenListingChildren() {

        abdmChildAbhaGateway.listChildren(SESSION_TOKEN, PARENT_TOKEN, BENEFIT_NAME);

        verify(abdmClient).get(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_PROFILE_CHILDREN),
                tokensCaptor.capture(),
                headersCaptor.capture(),
                eq(JsonNode.class)
        );

        assertEquals(PARENT_TOKEN, tokensCaptor.getValue().abhaToken(), "the parent's, not a child's");
        assertEquals(Map.of("Benefit-Name", BENEFIT_NAME), headersCaptor.getValue());
    }

    /**
     * Creating a child posts to the shared enrolment endpoint under {@code authMethods: ["child"]}, and
     * the parent's token is the entire authority for it — the child has no identity to authenticate.
     */
    @Test
    void shouldCreateTheChildUnderTheParentsTokenOnTheSharedEnrolmentEndpoint() {

        abdmChildAbhaGateway.createChild(SESSION_TOKEN, PARENT_TOKEN, createRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR),
                abdmRequestCaptor.capture(),
                tokensCaptor.capture(),
                any(),
                eq(JsonNode.class)
        );

        AbdmEnrolByAadhaarRequest sent = (AbdmEnrolByAadhaarRequest) abdmRequestCaptor.getValue();

        assertEquals(List.of("child"), sent.authData().authMethods());
        assertEquals(PARENT_TOKEN, tokensCaptor.getValue().abhaToken(), "the parent authenticates, not the child");
        assertEquals("abha-enrollment", sent.consent().code());
    }

    /**
     * <strong>{@code parentConsent} is the string {@code "true"}, not the JSON boolean.</strong> ABDM
     * quotes it in their own sample, and Jackson would happily emit {@code true} unquoted from a Java
     * boolean — a different JSON type, on the one field that carries the legal basis for the call.
     */
    @Test
    void shouldSendParentConsentAsAQuotedStringBecauseThatIsWhatAbdmAsksFor() throws Exception {

        abdmChildAbhaGateway.createChild(SESSION_TOKEN, PARENT_TOKEN, createRequest());

        JsonNode block = capturedCreateBodyAsJson().get("authData").get("child");

        assertTrue(block.get("parentConsent").isTextual(), "a string, as ABDM has it: " + block);
        assertEquals("true", block.get("parentConsent").asText());
    }

    /** Three fields for the date on create — and one on the update. Both are ABDM's. */
    @Test
    void shouldSplitTheChildsDateOfBirthIntoThreeFieldsOnCreate() throws Exception {

        JsonNode block = capturedCreateBodyAsJson().get("authData").get("child");

        assertEquals("5", block.get("dayOfBirth").asText());
        assertEquals("3", block.get("monthOfBirth").asText());
        assertEquals("2024", block.get("yearOfBirth").asText());
        assertFalse(block.has("dob"), "that is the update call's shape, not this one's");
    }

    /**
     * <strong>The update sends no citizen token.</strong> Not the child's, and — the tempting mistake —
     * not the parent's either. ABDM names the child by the ABHA number in the body, and forwarding a
     * token would add a second answer to a question already answered.
     */
    @Test
    void shouldSendNoCitizenTokenOnTheUpdateBecauseTheBodyNamesTheChild() {

        abdmChildAbhaGateway.updateChild(SESSION_TOKEN, updateRequest());

        verify(abdmClient).patch(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT),
                abdmRequestCaptor.capture(),
                tokensCaptor.capture(),
                headersCaptor.capture(),
                eq(JsonNode.class)
        );

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken(), "ours, always");
        assertFalse(tokens.hasAbhaToken(), "ABDM asks for none here — the body names the child");
        assertFalse(tokens.hasTransactionToken());

        assertEquals(Map.of("Benefit-Name", BENEFIT_NAME), headersCaptor.getValue());
    }

    /**
     * The child's ABHA number goes in plaintext, hyphens stripped — ABDM's sample sends it unencrypted,
     * and their collection says "encrypted" wherever it means encrypted.
     */
    @Test
    void shouldSendTheChildsAbhaNumberInPlaintextWithHyphensStripped() {

        abdmChildAbhaGateway.updateChild(SESSION_TOKEN, updateRequest());

        verify(abdmClient).patch(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        AbdmChildProfileUpdateRequest sent =
                (AbdmChildProfileUpdateRequest) abdmRequestCaptor.getValue();

        assertEquals(CHILD_ABHA_PLAIN, sent.abhaNumber());
        assertEquals("2024-03-05", sent.dob(), "one string here, three fields on create");
    }

    /** It is a PATCH. ABDM enforces the verb on this path, and a POST to it is rejected. */
    @Test
    void shouldUsePatchAndNotPostForTheUpdate() {

        abdmChildAbhaGateway.updateChild(SESSION_TOKEN, updateRequest());

        verify(abdmClient).patch(any(), any(), any(), any(), any(), any());
        verify(abdmClient, never()).post(any(), any(), any(), any(), any(), any());
    }

    /** Not one field in this module is a secret, so the encryptor is never reached at all. */
    @Test
    void shouldEncryptNothingAnywhereInTheChildFlow() {

        abdmChildAbhaGateway.listChildren(SESSION_TOKEN, PARENT_TOKEN, BENEFIT_NAME);
        abdmChildAbhaGateway.createChild(SESSION_TOKEN, PARENT_TOKEN, createRequest());
        abdmChildAbhaGateway.updateChild(SESSION_TOKEN, updateRequest());

        verifyNoInteractions(abdmEncryptionService);
    }

    private JsonNode capturedCreateBodyAsJson() throws Exception {

        abdmChildAbhaGateway.createChild(SESSION_TOKEN, PARENT_TOKEN, createRequest());

        verify(abdmClient, org.mockito.Mockito.atLeastOnce())
                .post(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        return objectMapper.readTree(objectMapper.writeValueAsString(abdmRequestCaptor.getValue()));
    }

    private CreateChildAbhaRequest createRequest() {

        CreateChildAbhaRequest request = new CreateChildAbhaRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setName("Baby Devi");
        request.setGender("F");
        request.setDayOfBirth("5");
        request.setMonthOfBirth("3");
        request.setYearOfBirth("2024");
        request.setParentConsent(true);

        return request;
    }

    private UpdateChildAbhaRequest updateRequest() {

        UpdateChildAbhaRequest request = new UpdateChildAbhaRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setAbhaNumber(CHILD_ABHA_HYPHENATED);
        request.setDob("2024-03-05");
        request.setName("Baby Devi");
        request.setGender("F");

        return request;
    }
}
