package com.rizora.core.modules.abdm.m1.benefit.linkdelink.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitAction;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.dto.abdm.AbdmBenefitRequest;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request.BenefitLinkRequest;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The benefit endpoint is the most dangerous one in Rizora so far, for a reason that has nothing to do
 * with its complexity: <strong>link and de-link are the same call, one word apart, and the wrong one
 * succeeds.</strong> There is no validation error to catch it, no 4xx, no clue in the response — just a
 * real citizen quietly removed from a real benefit scheme, and a 200.
 * <p>
 * So the tests here are not really about assembling a body correctly. They are about the three ways this
 * particular endpoint can do the wrong thing while looking like it worked: the wrong action, the wrong
 * citizen, and the scheme name going missing.
 */
@ExtendWith(MockitoExtension.class)
class AbdmBenefitLinkGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";
    private static final String XML_UID = "uid-from-offline-ekyc-xml";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmBenefitLinkGateway abdmBenefitLinkGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        // Lenient: the citizen-token identifier encrypts nothing at all, because it sends nothing.
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * <strong>The one that matters.</strong> Link and de-link must differ in the scope and in
     * <em>nothing else</em> — because if anything else differed, that would be a second signal ABDM could
     * read, and there isn't one. This pins the fact that the single word is load-bearing, and pins which
     * word goes with which action.
     * <p>
     * Reversing these two constants is a one-character edit that no other test in this file would catch.
     */
    @Test
    void shouldSeparateLinkFromDeLinkByTheScopeAloneAndSendTheRightWordForEach() {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, null, BenefitAction.LINK, request(BenefitIdentifier.ABHA_NUMBER));
        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, null, BenefitAction.DE_LINK, request(BenefitIdentifier.ABHA_NUMBER));

        verify(abdmClient, times(2))
                .post(any(), any(), abdmRequestCaptor.capture(), any(), any(), any());

        AbdmBenefitRequest linked = (AbdmBenefitRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmBenefitRequest deLinked = (AbdmBenefitRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("link"), linked.scope(), "link must send exactly 'link'");
        assertEquals(List.of("de-link"), deLinked.scope(), "de-link must send exactly 'de-link'");

        // Everything else is byte-identical, which is precisely the hazard this endpoint carries.
        assertEquals(linked.loginHint(), deLinked.loginHint());
        assertEquals(linked.loginId(), deLinked.loginId());
    }

    /**
     * The citizen-token body must carry <strong>no identifier at all</strong> — ABDM omits
     * {@code loginHint} and {@code loginId} entirely and reads the citizen from the {@code X-token}
     * header.
     * <p>
     * Asserted on the serialized JSON rather than the record, because a Java null and an absent key are
     * the same object here and very much not the same request.
     */
    @Test
    void shouldSendNoIdentifierInTheBodyWhenTheCitizensOwnTokenNamesThem() throws Exception {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, ABHA_TOKEN, BenefitAction.LINK, request(BenefitIdentifier.ABHA_TOKEN));

        JsonNode body = capturedBodyAsJson();

        assertFalse(body.has("loginHint"), "no loginHint belongs on the token call: " + body);
        assertFalse(body.has("loginId"), "no loginId belongs on the token call: " + body);
        assertTrue(body.has("scope"), "the scope is all that is left: " + body);
    }

    /** The number is encrypted, and the hyphens a hospital reads off the card are gone before it is. */
    @Test
    void shouldStripHyphensFromTheAbhaNumberBeforeEncryptingIt() {

        BenefitLinkRequest request = request(BenefitIdentifier.ABHA_NUMBER);
        request.setAbhaNumber(ABHA_NUMBER_HYPHENATED);

        abdmBenefitLinkGateway.linkOrDelink(SESSION_TOKEN, null, BenefitAction.LINK, request);

        verify(abdmEncryptionService).encrypt(ABHA_NUMBER_PLAIN, SESSION_TOKEN);

        AbdmBenefitRequest sent = capturedBody();

        assertEquals("abha-number", sent.loginHint());
        assertEquals(CIPHERTEXT, sent.loginId(), "the number never leaves us in plaintext");
    }

    /**
     * The xmlUid goes under ABDM's camelCase hint — {@code xmlUid}, not {@code xml-uid} as every other
     * hint in this codebase is spelled. There is no rule to infer, only a value to copy.
     */
    @Test
    void shouldSendTheXmlUidEncryptedUnderAbdmsCamelCaseHint() {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, null, BenefitAction.LINK, request(BenefitIdentifier.XML_UID));

        verify(abdmEncryptionService).encrypt(XML_UID, SESSION_TOKEN);

        AbdmBenefitRequest sent = capturedBody();

        assertEquals("xmlUid", sent.loginHint(), "ABDM's spelling, not ours");
        assertEquals(CIPHERTEXT, sent.loginId());
    }

    /**
     * <strong>The wrong-citizen guard.</strong> The citizen's token is sent only when the citizen is what
     * identifies them. Forward it alongside an ABHA number and ABDM has two answers to "who is this" —
     * and could act on the token's citizen while the hospital believed it was acting on the number's.
     */
    @ParameterizedTest
    @EnumSource(BenefitIdentifier.class)
    void shouldSendTheCitizensTokenOnlyWhenTheCitizenIsTheIdentifier(BenefitIdentifier identifier) {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, ABHA_TOKEN, BenefitAction.LINK, request(identifier));

        verify(abdmClient).post(any(), any(), any(), tokensCaptor.capture(), any(), any());

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken(), "ours is always sent");

        if (identifier == BenefitIdentifier.ABHA_TOKEN) {
            assertEquals(ABHA_TOKEN, tokens.abhaToken(), "the citizen's token IS the identification here");
        } else {
            assertNull(
                    tokens.abhaToken(),
                    identifier + " names the citizen in the body — forwarding a second identification"
                            + " could act on a different person entirely"
            );
        }

        // No flow here has a login in progress, so the third token never applies.
        assertFalse(tokens.hasTransactionToken());
    }

    /**
     * The scheme travels as a header, not a body field — the one non-token header Rizora sends. It is
     * required on every one of these calls, whichever way the citizen is named.
     */
    @ParameterizedTest
    @EnumSource(BenefitIdentifier.class)
    void shouldAlwaysNameTheSchemeInAbdmsBenefitNameHeaderVerbatim(BenefitIdentifier identifier) {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, ABHA_TOKEN, BenefitAction.DE_LINK, request(identifier));

        verify(abdmClient).post(any(), any(), any(), any(), headersCaptor.capture(), any());

        assertEquals(
                Map.of("BENEFIT_NAME", BENEFIT_NAME),
                headersCaptor.getValue(),
                "ABDM's header name, their capitals and underscore, and the scheme relayed untouched"
        );
    }

    /** One path serves all six requests, and it is ABDM's camelCase one. */
    @Test
    void shouldPostToAbdmsBenefitPath() {

        abdmBenefitLinkGateway.linkOrDelink(
                SESSION_TOKEN, ABHA_TOKEN, BenefitAction.LINK, request(BenefitIdentifier.ABHA_TOKEN));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_BENEFIT_LINK_DELINK),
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

    private JsonNode capturedBodyAsJson() throws Exception {

        return objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));
    }

    /** A request carrying only what its identifier calls for — the service rejects anything else. */
    private BenefitLinkRequest request(BenefitIdentifier identifier) {

        BenefitLinkRequest request = new BenefitLinkRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(identifier);

        switch (identifier) {
            case ABHA_NUMBER -> request.setAbhaNumber(ABHA_NUMBER_PLAIN);
            case XML_UID -> request.setXmlUid(XML_UID);
            case ABHA_TOKEN -> { /* nothing in the body names the citizen */ }
        }

        return request;
    }
}
