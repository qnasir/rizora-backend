package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.dto.request.VerifyPasswordRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginSearchRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The password flow inverts the rule the rest of this package runs on: here the ABHA number is
 * <em>plaintext</em> and only the password is encrypted. Encrypting both would leave ABDM unable to
 * find whose password to check — and their error would not say so. That, and ABDM's {@code "ABHANumber"}
 * spelling, are what these tests exist for.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAbhaNumberPasswordGatewayTest {

    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";
    private static final String PASSWORD = "s3cret-passw0rd";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAbhaNumberPasswordGateway abdmAbhaNumberPasswordGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    // ---------- search ----------

    /** ABDM has to read this number to find the account, so nothing about it may be encrypted. */
    @Test
    void shouldSearchWithAPlaintextAbhaNumberAndEncryptNothing() {

        abdmAbhaNumberPasswordGateway.search(TOKEN, searchRequest(ABHA_NUMBER_PLAIN));

        AbdmLoginSearchRequest sent = (AbdmLoginSearchRequest) captureAbdmRequest();

        assertEquals(ABHA_NUMBER_PLAIN, sent.abhaNumber());
        verifyNoInteractions(abdmEncryptionService);
    }

    /** ABDM's spelling. Jackson would emit "abhaNumber", which ABDM reads as the field being absent. */
    @Test
    void shouldSerialiseTheSearchFieldWithAbdmsCapitalisation() throws Exception {

        abdmAbhaNumberPasswordGateway.search(TOKEN, searchRequest(ABHA_NUMBER_PLAIN));

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"ABHANumber\":"), "expected ABDM's spelling in: " + json);
        assertFalse(json.contains("\"abhaNumber\":"), "camelCase would be invisible to ABDM: " + json);
    }

    @Test
    void shouldSearchOnTheLoginSearchEndpoint() {

        abdmAbhaNumberPasswordGateway.search(TOKEN, searchRequest(ABHA_NUMBER_PLAIN));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_SEARCH),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    @Test
    void shouldStripHyphensFromTheSearchedNumber() {

        abdmAbhaNumberPasswordGateway.search(TOKEN, searchRequest(ABHA_NUMBER_HYPHENATED));

        assertEquals(ABHA_NUMBER_PLAIN, ((AbdmLoginSearchRequest) captureAbdmRequest()).abhaNumber());
    }

    // ---------- verify ----------

    /**
     * The inversion, stated as plainly as it can be: exactly one of the two values is encrypted, and it
     * is the password. Getting this backwards sends ABDM an unreadable account identifier.
     */
    @Test
    void shouldEncryptThePasswordAndLeaveTheAbhaNumberInTheClear() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmAbhaNumberPasswordGateway.verifyPassword(TOKEN, verifyRequest(ABHA_NUMBER_PLAIN));

        AbdmLoginVerifyRequest.Password password =
                ((AbdmLoginVerifyRequest) captureAbdmRequest()).authData().password();

        assertEquals(CIPHERTEXT, password.password());
        assertNotEquals(PASSWORD, password.password(), "the password must never go out in the clear");

        assertEquals(ABHA_NUMBER_PLAIN, password.abhaNumber());
        assertNotEquals(CIPHERTEXT, password.abhaNumber(), "ABDM must be able to read the ABHA number");

        // One value encrypted, and it is the password — not the number beside it.
        verify(abdmEncryptionService, times(1)).encrypt(eq(PASSWORD), eq(TOKEN));
        verify(abdmEncryptionService, never()).encrypt(eq(ABHA_NUMBER_PLAIN), any());
    }

    @Test
    void shouldSerialiseTheVerifyFieldWithAbdmsCapitalisation() throws Exception {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmAbhaNumberPasswordGateway.verifyPassword(TOKEN, verifyRequest(ABHA_NUMBER_PLAIN));

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"ABHANumber\":"), "expected ABDM's spelling in: " + json);
        assertFalse(json.contains("\"abhaNumber\":"), "camelCase would be invisible to ABDM: " + json);
    }

    @Test
    void shouldVerifyUnderTheLoginAndPasswordVerifyScopeOnTheSharedVerifyEndpoint() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmAbhaNumberPasswordGateway.verifyPassword(TOKEN, verifyRequest(ABHA_NUMBER_PLAIN));

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("abha-login", "password-verify"), sent.scope());
        assertEquals(List.of("password"), sent.authData().authMethods());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    /**
     * One record now serves two auth methods on this endpoint. The OTP block must not appear — and with
     * it, no txnId: there is no transaction in the password flow to refer to.
     */
    @Test
    void shouldSendThePasswordBlockAloneAndCarryNoTransaction() throws Exception {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmAbhaNumberPasswordGateway.verifyPassword(TOKEN, verifyRequest(ABHA_NUMBER_PLAIN));

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();
        assertNull(sent.authData().otp());

        String json = objectMapper.writeValueAsString(sent);

        assertFalse(json.contains("\"otp\""), "the otp block should be absent, but was: " + json);
        assertFalse(json.contains("txnId"), "the password flow has no transaction, but sent: " + json);
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private AbhaNumberRequest searchRequest(String abhaNumber) {

        AbhaNumberRequest request = new AbhaNumberRequest();
        request.setAbhaNumber(abhaNumber);

        return request;
    }

    private VerifyPasswordRequest verifyRequest(String abhaNumber) {

        VerifyPasswordRequest request = new VerifyPasswordRequest();
        request.setAbhaNumber(abhaNumber);
        request.setPassword(PASSWORD);

        return request;
    }
}
