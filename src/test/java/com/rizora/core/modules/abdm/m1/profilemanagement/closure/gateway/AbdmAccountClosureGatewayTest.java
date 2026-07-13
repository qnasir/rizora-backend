package com.rizora.core.modules.abdm.m1.profilemanagement.closure.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.abdm.AbdmAccountClosureRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureVerifyRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * These are the requests whose bugs cannot be fixed afterwards.
 * <p>
 * Deactivate and delete are the same body with one word changed, and ABDM answers 200 to both. Everything
 * here is about that word — that each action sends its own, that nothing <em>else</em> differs between
 * them, and that no caller-supplied value can reach it.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAccountClosureGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String TXN_ID = "txn-1";
    private static final String OTP = "123456";
    private static final String PASSWORD = "citizen-password";
    private static final List<String> REASONS = List.of("moved abroad", "duplicate account");

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAccountClosureGateway abdmAccountClosureGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @BeforeEach
    void encryptionEchoesEachValue() {
        when(abdmEncryptionService.encrypt(any(), any()))
                .thenAnswer(call -> "encrypted(" + call.getArgument(0) + ")");
    }

    /** Each action sends its own word, and ABDM's exact spelling of it — note the hyphen in de-activate. */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldSendEachActionsOwnScopeWordExactlyAsAbdmSpellsIt(AccountClosureAction action) {

        abdmAccountClosureGateway.verifyOtpAndClose(SESSION_TOKEN, ABHA_TOKEN, action, verifyRequest());

        String expected = action == AccountClosureAction.DELETE ? "delete" : "de-activate";

        assertEquals(List.of("abha-profile", expected), capturedBody().scope());
    }

    /**
     * <strong>The one that matters.</strong> Deactivate and delete must differ in the scope and in
     * <em>nothing else</em> — because if anything else differed, that would be a second signal, and there
     * isn't one. This pins the word as load-bearing, and pins which word goes with which action.
     * <p>
     * Swapping the two constants is a one-line edit that no other test in this file would catch, and it
     * would destroy citizens who asked to be switched off.
     */
    @Test
    void shouldSeparateDeactivateFromDeleteByTheScopeAloneAndSendTheRightWordForEach() {

        abdmAccountClosureGateway.verifyOtpAndClose(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DEACTIVATE, verifyRequest());
        abdmAccountClosureGateway.verifyOtpAndClose(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DELETE, verifyRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmAccountClosureRequest deactivated =
                (AbdmAccountClosureRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmAccountClosureRequest deleted =
                (AbdmAccountClosureRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("abha-profile", "de-activate"), deactivated.scope());
        assertEquals(List.of("abha-profile", "delete"), deleted.scope());
        assertNotEquals(deactivated.scope(), deleted.scope());

        // Everything else is byte-identical, which is precisely the hazard.
        assertEquals(deactivated.reasons(), deleted.reasons());
        assertEquals(deactivated.authData().authMethods(), deleted.authData().authMethods());
        assertEquals(deactivated.authData().otp().txnId(), deleted.authData().otp().txnId());
    }

    /**
     * {@code reasons} is a top-level array beside {@code authData} — a third field on a verify body, which
     * no other flow in Rizora has. Relayed exactly as the caller wrote it.
     */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldRelayTheReasonsVerbatimAsAbdmsTopLevelArray(AccountClosureAction action) throws Exception {

        abdmAccountClosureGateway.verifyOtpAndClose(SESSION_TOKEN, ABHA_TOKEN, action, verifyRequest());

        JsonNode body = capturedBodyAsJson();

        assertTrue(body.has("reasons"), "top-level, beside authData — not inside it: " + body);
        assertEquals(REASONS, objectMapper.convertValue(body.get("reasons"), List.class));
    }

    /**
     * <strong>The closure password block holds one field.</strong> Not the login body's {@code ABHANumber}
     * plus {@code password}, and not the change body's {@code oldPassword} plus {@code newPassword} — three
     * incompatible shapes for a block ABDM names the same in all three, all sending
     * {@code authMethods: ["password"]}.
     */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldSendTheOneFieldPasswordBlockAndNeitherOfTheOtherTwoShapes(AccountClosureAction action)
            throws Exception {

        abdmAccountClosureGateway.verifyPasswordAndClose(
                SESSION_TOKEN, ABHA_TOKEN, action, passwordRequest());

        JsonNode body = capturedBodyAsJson();
        JsonNode block = body.get("authData").get("password");

        assertEquals(List.of("password"), objectMapper.convertValue(
                body.get("authData").get("authMethods"), List.class));

        assertEquals("encrypted(" + PASSWORD + ")", block.get("password").asText());
        assertEquals(1, block.size(), "exactly one field: " + block);

        assertFalse(block.has("ABHANumber"), "that is the login block, which merely proves the password");
        assertFalse(block.has("oldPassword"), "and that is the change block, which replaces it");

        // And no OTP block: omitted entirely, not sent as a null.
        assertFalse(body.get("authData").has("otp"), body.toString());
    }

    /** Nothing a citizen typed reaches ABDM in the clear — the OTP and the password alike. */
    @Test
    void shouldEncryptTheOtpAndThePassword() {

        abdmAccountClosureGateway.verifyOtpAndClose(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DELETE, verifyRequest());
        verify(abdmEncryptionService).encrypt(OTP, SESSION_TOKEN);

        abdmAccountClosureGateway.verifyPasswordAndClose(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DELETE, passwordRequest());
        verify(abdmEncryptionService).encrypt(PASSWORD, SESSION_TOKEN);
    }

    /** Both tokens: a citizen ending their own ABHA must already have proved who they are. */
    @Test
    void shouldSendBothTokensToTheAccountVerifyEndpoint() {

        abdmAccountClosureGateway.verifyOtpAndClose(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DEACTIVATE, verifyRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY),
                any(),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        assertEquals(SESSION_TOKEN, tokensCaptor.getValue().sessionToken());
        assertEquals(ABHA_TOKEN, tokensCaptor.getValue().abhaToken());
    }

    private AbdmAccountClosureRequest capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return (AbdmAccountClosureRequest) abdmRequestCaptor.getValue();
    }

    private JsonNode capturedBodyAsJson() throws Exception {

        return objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));
    }

    private ClosureVerifyRequest verifyRequest() {

        ClosureVerifyRequest request = new ClosureVerifyRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);
        request.setReasons(REASONS);

        return request;
    }

    private ClosureByPasswordRequest passwordRequest() {

        ClosureByPasswordRequest request = new ClosureByPasswordRequest();
        request.setPassword(PASSWORD);
        request.setReasons(REASONS);

        return request;
    }
}
