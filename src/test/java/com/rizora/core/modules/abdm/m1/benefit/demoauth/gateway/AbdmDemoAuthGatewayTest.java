package com.rizora.core.modules.abdm.m1.benefit.demoauth.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.dto.request.DemoAuthEnrolRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Demographic enrolment is where several of ABDM's naming inconsistencies meet at once, and every one of
 * them fails silently — a wrong key is read as an absent field, never as a misspelled one. So these tests
 * assert the <strong>serialized JSON</strong> rather than the Java object: the object being right is not
 * the property that matters.
 */
@ExtendWith(MockitoExtension.class)
class AbdmDemoAuthGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String AADHAAR = "123412341234";
    private static final String PHOTO = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmDemoAuthGateway abdmDemoAuthGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * <strong>The auth block must serialize as {@code demo_auth}, with the underscore.</strong>
     * <p>
     * Jackson's default would emit {@code demoAuth} from the Java component name, and ABDM would read the
     * block as <em>missing</em> rather than misspelled — a 400 that says nothing about the real cause.
     * This is the same trap as the iris's capital-P {@code "Pid"}, and it is caught the same way.
     */
    @Test
    void shouldSerializeTheAuthBlockUnderAbdmsUnderscoredKey() throws Exception {

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        JsonNode body = capturedBodyAsJson();
        JsonNode authData = body.get("authData");

        assertTrue(authData.has("demo_auth"), "ABDM's key, with the underscore: " + authData);
        assertFalse(authData.has("demoAuth"), "Jackson's default would be read as an absent block");

        assertEquals(List.of("demo_auth"), objectMapper.convertValue(
                authData.get("authMethods"), List.class));
    }

    /**
     * The Aadhaar number is {@code aadhaarNumber} in this block — where the three biometric blocks on the
     * very same endpoint call the identical value {@code aadhaar}. No rule connects them.
     */
    @Test
    void shouldNameTheAadhaarFieldAsAadhaarNumberAndNotAsAadhaar() throws Exception {

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        JsonNode block = capturedBodyAsJson().get("authData").get("demo_auth");

        assertTrue(block.has("aadhaarNumber"), "ABDM's name for it here: " + block);
        assertFalse(block.has("aadhaar"), "that is the biometric blocks' name for the same value");
    }

    /**
     * The Aadhaar number is encrypted. <strong>Nothing else is</strong> — and the photo especially cannot
     * be: RSA under a 4096-bit key carries 470 bytes, which is not a photograph.
     */
    @Test
    void shouldEncryptOnlyTheAadhaarNumberAndLeaveTheDemographicsAndPhotoInPlaintext() throws Exception {

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        verify(abdmEncryptionService).encrypt(AADHAAR, SESSION_TOKEN);
        verify(abdmEncryptionService, org.mockito.Mockito.times(1)).encrypt(any(), any());

        JsonNode block = capturedBodyAsJson().get("authData").get("demo_auth");

        assertEquals(CIPHERTEXT, block.get("aadhaarNumber").asText());
        assertEquals("Asha Devi", block.get("name").asText(), "matched by UIDAI, so sent as written");
        assertEquals(PHOTO, block.get("profilePhoto").asText(), "Base64, never RSA — it would not fit");
    }

    /**
     * <strong>The scheme header is hyphenated here.</strong> The link and search calls send
     * {@code BENEFIT_NAME}; this endpoint wants {@code Benefit-Name}. An underscore is not a hyphen, and a
     * server matching on one will not see the other — so sending the wrong one would not error, it would
     * simply arrive as no scheme at all.
     */
    @Test
    void shouldNameTheSchemeInAbdmsHyphenatedHeaderNotTheUnderscoredOne() {

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        verify(abdmClient).post(any(), any(), any(), any(), headersCaptor.capture(), any());

        Map<String, String> headers = headersCaptor.getValue();

        assertEquals(Map.of("Benefit-Name", BENEFIT_NAME), headers);
        assertFalse(headers.containsKey("BENEFIT_NAME"), "that is a different header, on other endpoints");
    }

    /**
     * It posts to the ordinary enrolment endpoint — the one the OTP and biometric flows use — and carries
     * no citizen token, because this call is what brings the citizen into existence.
     */
    @Test
    void shouldPostToTheSharedEnrolmentEndpointWithNoCitizenToken() {

        ArgumentCaptor<AbdmTokens> tokens = ArgumentCaptor.forClass(AbdmTokens.class);

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR),
                any(),
                tokens.capture(),
                any(),
                eq(JsonNode.class)
        );

        assertEquals(SESSION_TOKEN, tokens.getValue().sessionToken());
        assertFalse(tokens.getValue().hasAbhaToken(), "the citizen does not exist yet — there is no token");
    }

    /** The consent block ABDM requires on anything acting for a citizen. */
    @Test
    void shouldCarryTheEnrolmentConsent() {

        abdmDemoAuthGateway.enrol(SESSION_TOKEN, request());

        AbdmEnrolByAadhaarRequest sent = capturedBody();

        assertEquals("abha-enrollment", sent.consent().code());
        assertEquals("1.4", sent.consent().version());
    }

    private AbdmEnrolByAadhaarRequest capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        return (AbdmEnrolByAadhaarRequest) abdmRequestCaptor.getValue();
    }

    private JsonNode capturedBodyAsJson() throws Exception {

        return objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));
    }

    private DemoAuthEnrolRequest request() {

        DemoAuthEnrolRequest request = new DemoAuthEnrolRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setAadhaarNumber(AADHAAR);
        request.setName("Asha Devi");
        request.setGender("F");
        request.setDateOfBirth("1990-01-01");
        request.setMobile("9876543210");
        request.setAddress("New Delhi");
        request.setPincode("110092");
        request.setProfilePhoto(PHOTO);

        return request;
    }
}
