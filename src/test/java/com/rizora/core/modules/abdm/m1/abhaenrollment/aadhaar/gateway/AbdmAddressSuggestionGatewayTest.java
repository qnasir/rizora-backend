package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The only ABDM call in this flow that carries its transaction in a header rather than in the body.
 * The header's name is ABDM's — {@code Transaction_Id}, underscore and capitals included — and a
 * typo in it would not fail loudly, it would just look like a transaction that does not exist.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAddressSuggestionGatewayTest {

    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "txn-123";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<Map<String, String>> headersCaptor;

    @Test
    void shouldSendTheTransactionInAbdmsHeaderNotTheBody() {

        abdmAadhaarEnrollmentGateway.suggestAbhaAddresses(TOKEN, TXN_ID);

        verify(abdmClient).get(any(), any(), any(), headersCaptor.capture(), any());

        assertEquals(Map.of("Transaction_Id", TXN_ID), headersCaptor.getValue());
    }

    @Test
    void shouldGetTheSuggestionEndpointOnTheAbhaHostWithTheCallersToken() {

        abdmAadhaarEnrollmentGateway.suggestAbhaAddresses(TOKEN, TXN_ID);

        verify(abdmClient).get(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ADDRESS_SUGGESTION),
                eq(AbdmTokens.session(TOKEN)),
                any(),
                eq(JsonNode.class)
        );
    }

    /** Nothing here is sensitive, so there is nothing to encrypt — and no reason to fetch a key. */
    @Test
    void shouldNotReachForTheEncryptionKeyAtAll() {

        abdmAadhaarEnrollmentGateway.suggestAbhaAddresses(TOKEN, TXN_ID);

        verifyNoInteractions(abdmEncryptionService);
    }
}
