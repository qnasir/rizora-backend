package com.rizora.core.modules.abdm.m1.benefit.search.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.dto.abdm.AbdmBenefitRequest;
import com.rizora.core.modules.abdm.m1.benefit.search.BenefitSearchIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.search.dto.request.BenefitSearchRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Two endpoints, one question, and they disagree about almost everything — including whether the
 * citizen's ABHA number is a secret. These tests pin that disagreement in place, because the temptation
 * to "tidy" one into the other is real and would break a live call silently.
 */
@ExtendWith(MockitoExtension.class)
class AbdmBenefitSearchGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";
    private static final String XML_UID = "uid-from-offline-ekyc-xml";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmBenefitSearchGateway abdmBenefitSearchGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    @Captor
    private ArgumentCaptor<String> pathCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        // Lenient: the GET encrypts nothing at all — that is the whole point of one of these tests.
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * The scope is {@code search} — <strong>not</strong> {@code search-abha}, which belongs to the
     * find-ABHA login flow and is rejected here. The two are one hyphen and a word apart and mean
     * unrelated things.
     */
    @ParameterizedTest
    @EnumSource(BenefitSearchIdentifier.class)
    void shouldSendTheBenefitSearchScopeAndNotTheFindAbhaOne(BenefitSearchIdentifier identifier) {

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request(identifier));

        AbdmBenefitRequest sent = capturedBody();

        assertEquals(List.of("search"), sent.scope());
        assertFalse(sent.scope().contains("search-abha"), "that scope belongs to a different flow entirely");
    }

    /** Every search names its citizen in the body, encrypted, under the hint the identifier carries. */
    @ParameterizedTest
    @EnumSource(BenefitSearchIdentifier.class)
    void shouldEncryptTheIdentifierUnderItsOwnHint(BenefitSearchIdentifier identifier) {

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request(identifier));

        AbdmBenefitRequest sent = capturedBody();

        assertEquals(identifier.getLoginHint(), sent.loginHint());
        assertEquals(CIPHERTEXT, sent.loginId(), "the identifier never leaves us in plaintext on the POST");
        assertNotNull(sent.loginHint(), "unlike linking, there is no bodyless search");
    }

    /** Hyphens off before encrypting, as everywhere else an ABHA number goes to ABDM. */
    @Test
    void shouldStripHyphensFromTheAbhaNumberBeforeEncryptingIt() {

        BenefitSearchRequest request = request(BenefitSearchIdentifier.ABHA_NUMBER);
        request.setAbhaNumber(ABHA_NUMBER_HYPHENATED);

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request);

        verify(abdmEncryptionService).encrypt(ABHA_NUMBER_PLAIN, SESSION_TOKEN);
    }

    /** The scheme travels in ABDM's header on the POST, as it does on the link calls. */
    @ParameterizedTest
    @EnumSource(BenefitSearchIdentifier.class)
    void shouldNameTheSchemeInTheBenefitNameHeaderOnThePost(BenefitSearchIdentifier identifier) {

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request(identifier));

        verify(abdmClient).post(any(), any(), any(), any(), headersCaptor.capture(), any());

        assertEquals(Map.of("BENEFIT_NAME", BENEFIT_NAME), headersCaptor.getValue());
    }

    /**
     * <strong>The GET puts the ABHA number in the URL, in plaintext, and encrypts nothing.</strong>
     * <p>
     * That is ABDM's design and it contradicts the POST directly above it, which seals the identical
     * value under RSA. Encrypting it here — the "obvious" consistency fix — would send ABDM a URL
     * containing base64 ciphertext and get a 404 for a citizen who exists.
     */
    @Test
    void shouldPutThePlaintextAbhaNumberInTheUrlAndEncryptNothingOnTheGet() {

        abdmBenefitSearchGateway.searchByAbhaNumber(SESSION_TOKEN, ABHA_NUMBER_HYPHENATED);

        verify(abdmClient).get(eq(AbdmHost.ABHA), pathCaptor.capture(), any(), eq(JsonNode.class));

        String path = pathCaptor.getValue();

        assertTrue(path.endsWith("/profile/benefit/abha/" + ABHA_NUMBER_PLAIN), "hyphens stripped: " + path);
        assertTrue(path.contains(ABHA_NUMBER_PLAIN), "and the number is plaintext, not ciphertext: " + path);
        assertFalse(path.contains(CIPHERTEXT), "encrypting it would be a 404 for a citizen who exists");

        verify(abdmEncryptionService, never()).encrypt(any(), any());
    }

    /**
     * And the GET names no scheme. ABDM's sample sends no {@code BENEFIT_NAME}, so neither do we — adding
     * one would be inventing a contract rather than copying one.
     */
    @Test
    void shouldSendNoBenefitNameHeaderOnTheGetBecauseAbdmSendsNone() {

        abdmBenefitSearchGateway.searchByAbhaNumber(SESSION_TOKEN, ABHA_NUMBER_PLAIN);

        // The 4-arg get() is the one with no extra headers at all — reaching for the 5-arg overload here
        // would mean we had invented a header ABDM never asked for.
        verify(abdmClient).get(any(), any(), any(), eq(JsonNode.class));
        verify(abdmClient, never()).get(any(), any(), any(), any(), any());
    }

    /** Neither call involves the citizen: there is no token-based benefit search, so only our token goes. */
    @Test
    void shouldSendOnlyOurOwnTokenOnBothCalls() {

        ArgumentCaptor<AbdmTokens> tokens = ArgumentCaptor.forClass(AbdmTokens.class);

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request(BenefitSearchIdentifier.XML_UID));
        abdmBenefitSearchGateway.searchByAbhaNumber(SESSION_TOKEN, ABHA_NUMBER_PLAIN);

        verify(abdmClient).post(any(), any(), any(), tokens.capture(), any(), any());
        verify(abdmClient).get(any(), any(), tokens.capture(), any());

        tokens.getAllValues().forEach(sent -> {
            assertEquals(SESSION_TOKEN, sent.sessionToken());
            assertFalse(sent.hasAbhaToken(), "ABDM offers no token-based benefit search");
            assertFalse(sent.hasTransactionToken());
        });
    }

    /** The POST goes to ABDM's search path, which is not the ABHA search path of the find-ABHA flow. */
    @Test
    void shouldPostToAbdmsBenefitSearchPath() {

        abdmBenefitSearchGateway.search(SESSION_TOKEN, request(BenefitSearchIdentifier.ABHA_NUMBER));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_BENEFIT_SEARCH),
                any(),
                any(),
                any(),
                eq(JsonNode.class)
        );
    }

    private AbdmBenefitRequest capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        return (AbdmBenefitRequest) abdmRequestCaptor.getValue();
    }

    private BenefitSearchRequest request(BenefitSearchIdentifier identifier) {

        BenefitSearchRequest request = new BenefitSearchRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(identifier);

        switch (identifier) {
            case ABHA_NUMBER -> request.setAbhaNumber(ABHA_NUMBER_PLAIN);
            case XML_UID -> request.setXmlUid(XML_UID);
        }

        return request;
    }
}
