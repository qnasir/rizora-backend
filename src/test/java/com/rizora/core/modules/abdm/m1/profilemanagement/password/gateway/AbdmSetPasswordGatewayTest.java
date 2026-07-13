package com.rizora.core.modules.abdm.m1.profilemanagement.password.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.abdm.AbdmChangePasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ChangePasswordRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Changing a password by proving the old one is, on the wire, almost the same request as <em>logging in</em>
 * with a password: same {@code authMethods: ["password"]}, same block name, adjacent endpoints. Only the
 * scope says which is meant, and the two do opposite things to a citizen's account.
 * <p>
 * So the tests are about the scope, the field names inside the block, and the fact that no password ever
 * leaves in the clear.
 */
@ExtendWith(MockitoExtension.class)
class AbdmSetPasswordGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String OLD = "old-password";
    private static final String NEW = "new-password";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmSetPasswordGateway abdmSetPasswordGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    /**
     * <strong>{@code change-password}, never {@code password-verify}.</strong> One replaces the citizen's
     * password; the other checks it so they can log in. Same auth method on the wire, same block name —
     * the scope is the only thing that tells ABDM which of the two this is.
     */
    @Test
    void shouldSendTheChangeScopeAndNeverTheVerifyOne() {

        encryptionEchoesEachValue();

        abdmSetPasswordGateway.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request(null));

        AbdmChangePasswordRequest sent = capturedBody();

        assertEquals(List.of("abha-profile", "change-password"), sent.scope());
        assertFalse(sent.scope().contains("password-verify"), "that proves a password — it does not set one");
        assertEquals(List.of("password"), sent.authData().authMethods());
    }

    /**
     * The block holds {@code oldPassword} and {@code newPassword} — not the login block's
     * {@code ABHANumber} and {@code password}. Two records, one field name in common, and no way to build
     * either into the other's shape.
     */
    @Test
    void shouldNameTheFieldsAsAbdmDoesAndNotAsTheLoginPasswordBlockDoes() throws Exception {

        encryptionEchoesEachValue();

        abdmSetPasswordGateway.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request(null));

        JsonNode block = capturedBodyAsJson().get("authData").get("password");

        assertTrue(block.has("oldPassword"), block.toString());
        assertTrue(block.has("newPassword"), block.toString());
        assertFalse(block.has("ABHANumber"), "that belongs to the login body, which does the opposite");
        assertFalse(block.has("password"), "and so does that");
    }

    /** Every password is encrypted — the old one included, since it is what authorises the change. */
    @Test
    void shouldEncryptEveryPasswordIncludingTheOldOneThatAuthorisesTheChange() throws Exception {

        encryptionEchoesEachValue();

        abdmSetPasswordGateway.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request(NEW));

        verify(abdmEncryptionService).encrypt(OLD, SESSION_TOKEN);

        // Twice: the new password and the confirmation are the same plaintext, and each is sealed on its
        // own. RSA-OAEP is randomised, so ABDM receives two different ciphertexts of the one value — which
        // is exactly why they cannot be compared on the wire, and why we compare them before encrypting.
        verify(abdmEncryptionService, org.mockito.Mockito.times(2)).encrypt(NEW, SESSION_TOKEN);

        JsonNode block = capturedBodyAsJson().get("authData").get("password");

        assertEquals("encrypted(" + OLD + ")", block.get("oldPassword").asText());
        assertEquals("encrypted(" + NEW + ")", block.get("newPassword").asText());
        assertEquals("encrypted(" + NEW + ")", block.get("confirmPassword").asText());
    }

    /**
     * ABDM's two samples disagree about {@code confirmPassword} — one sends it, one does not. So it is
     * <strong>omitted from the JSON entirely</strong> when the caller left it out, rather than sent as a
     * null that ABDM might read as an empty password.
     */
    @Test
    void shouldOmitConfirmPasswordEntirelyWhenTheCallerDidNotSendOne() throws Exception {

        encryptionEchoesEachValue();

        abdmSetPasswordGateway.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request(null));

        JsonNode block = capturedBodyAsJson().get("authData").get("password");

        assertFalse(block.has("confirmPassword"), "absent, not null: " + block);
        verify(abdmEncryptionService, org.mockito.Mockito.times(2)).encrypt(any(), any());
    }

    /** Both tokens: the citizen must already have proved who they are to change their own password. */
    @Test
    void shouldSendBothTokensToTheAccountVerifyEndpoint() {

        encryptionEchoesEachValue();

        abdmSetPasswordGateway.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request(null));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY),
                any(),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        assertEquals(SESSION_TOKEN, tokensCaptor.getValue().sessionToken());
        assertEquals(ABHA_TOKEN, tokensCaptor.getValue().abhaToken());
    }

    /** Makes each ciphertext traceable to its plaintext, so a swapped field cannot pass unnoticed. */
    private void encryptionEchoesEachValue() {

        when(abdmEncryptionService.encrypt(any(), any()))
                .thenAnswer(call -> "encrypted(" + call.getArgument(0) + ")");
    }

    private AbdmChangePasswordRequest capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return (AbdmChangePasswordRequest) abdmRequestCaptor.getValue();
    }

    private JsonNode capturedBodyAsJson() throws Exception {

        return objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));
    }

    private ChangePasswordRequest request(String confirmPassword) {

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword(OLD);
        request.setNewPassword(NEW);
        request.setConfirmPassword(confirmPassword);

        return request;
    }
}
