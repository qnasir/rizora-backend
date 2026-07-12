package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.abdm.AbdmEnrolByDocumentRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.CreateEnrolmentNumberRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The trap on this endpoint is the opposite of every other one in the flow: ABDM wants the licence
 * number and the citizen's details in <em>plaintext</em>. Encrypting them out of habit — or letting
 * an unset optional field go over as null — both produce a request ABDM rejects.
 */
@ExtendWith(MockitoExtension.class)
class AbdmCreateEnrolmentNumberGatewayTest {

    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "dl-txn-123";
    private static final String LICENCE = "DL-0420110149646";
    private static final String PHOTO = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmDrivingLicenceEnrollmentGateway abdmDrivingLicenceEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmEnrolByDocumentRequest> abdmRequestCaptor;

    /** The one endpoint in this flow that must NOT encrypt. */
    @Test
    void shouldSendTheLicenceNumberInPlaintextAndNeverReachForTheKey() {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, fullRequest());

        assertEquals(LICENCE, captureAbdmRequest().documentId());

        verifyNoInteractions(abdmEncryptionService);
    }

    @Test
    void shouldSayWhichDocumentIsBeingPresentedSoTheCallerNeverHasTo() {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, fullRequest());

        assertEquals("DRIVING_LICENCE", captureAbdmRequest().documentType());
    }

    @Test
    void shouldAttachTheEnrolmentConsent() {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, fullRequest());

        AbdmEnrolByDocumentRequest sent = captureAbdmRequest();

        assertEquals("abha-enrollment", sent.consent().code());
        assertEquals("1.4", sent.consent().version());
    }

    @Test
    void shouldCarryTheCitizensDetailsThrough() {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, fullRequest());

        AbdmEnrolByDocumentRequest sent = captureAbdmRequest();

        assertEquals(TXN_ID, sent.txnId());
        assertEquals("Asha", sent.firstName());
        assertEquals("Devi", sent.lastName());
        assertEquals("01-01-1990", sent.dob());
        assertEquals("F", sent.gender());
        assertEquals(PHOTO, sent.frontSidePhoto());
        assertEquals("560001", sent.pinCode());
    }

    /**
     * A citizen with no middle name, no reverse photo and no address must not have those fields sent
     * as null — the keys have to be absent, as they are when ABDM's own collection leaves them out.
     */
    @Test
    void shouldOmitUnsetOptionalFieldsRatherThanSendThemAsNull() throws Exception {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, minimalRequest());

        AbdmEnrolByDocumentRequest sent = captureAbdmRequest();
        assertNull(sent.middleName());
        assertNull(sent.backSidePhoto());

        String json = objectMapper.writeValueAsString(sent);

        for (String absent : new String[]{"middleName", "lastName", "backSidePhoto", "address", "state", "district", "pinCode"}) {
            assertFalse(json.contains(absent), absent + " should be absent from the JSON, but was: " + json);
        }
    }

    @Test
    void shouldPostToTheByDocumentEndpointOnTheAbhaHost() {

        abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(TOKEN, fullRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_DOCUMENT),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmEnrolByDocumentRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private CreateEnrolmentNumberRequest fullRequest() {

        CreateEnrolmentNumberRequest request = minimalRequest();
        request.setMiddleName("Kumari");
        request.setLastName("Devi");
        request.setBackSidePhoto(PHOTO);
        request.setAddress("12 MG Road");
        request.setState("Karnataka");
        request.setDistrict("Bengaluru");
        request.setPinCode("560001");

        return request;
    }

    private CreateEnrolmentNumberRequest minimalRequest() {

        CreateEnrolmentNumberRequest request = new CreateEnrolmentNumberRequest();
        request.setTxnId(TXN_ID);
        request.setDrivingLicenceNumber(LICENCE);
        request.setFirstName("Asha");
        request.setDob("01-01-1990");
        request.setGender("F");
        request.setFrontSidePhoto(PHOTO);

        return request;
    }
}
