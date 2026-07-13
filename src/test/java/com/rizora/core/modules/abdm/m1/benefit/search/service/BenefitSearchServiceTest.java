package com.rizora.core.modules.abdm.m1.benefit.search.service;

import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.benefit.search.BenefitSearchIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.search.dto.request.BenefitSearchRequest;
import com.rizora.core.modules.abdm.m1.benefit.search.gateway.AbdmBenefitSearchGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * A wrong search is a wrong answer rather than a wrong action, so this is the gentler half of the benefit
 * APIs. It is still strict about which citizen was meant — an answer about the wrong person is worse than
 * no answer, because it looks exactly like an answer about the right one.
 */
@ExtendWith(MockitoExtension.class)
class BenefitSearchServiceTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String ABHA_NUMBER = "91123412341234";
    private static final String XML_UID = "uid-from-offline-ekyc-xml";

    @Mock
    private AbdmBenefitSearchGateway abdmBenefitSearchGateway;

    @InjectMocks
    private BenefitSearchService benefitSearchService;

    /** Each identifier's own field is enough, and the request goes through untouched. */
    @ParameterizedTest
    @EnumSource(BenefitSearchIdentifier.class)
    void shouldAcceptARequestCarryingExactlyWhatItsIdentifierCallsFor(BenefitSearchIdentifier identifier) {

        BenefitSearchRequest request = request(identifier);

        benefitSearchService.search(SESSION_TOKEN, request);

        verify(abdmBenefitSearchGateway).search(eq(SESSION_TOKEN), eq(request));
    }

    /**
     * The extra is reported before the missing one. A caller who sent an xmlUid under {@code ABHA_NUMBER}
     * chose the wrong identifier; "abhaNumber is required" would be true and would send them hunting for
     * a field they deliberately left out.
     */
    @Test
    void shouldReportTheIdentifierThatDoesNotBelongBeforeTheOneThatIsMissing() {

        BenefitSearchRequest request = new BenefitSearchRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(BenefitSearchIdentifier.ABHA_NUMBER);
        request.setXmlUid(XML_UID);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitSearchService.search(SESSION_TOKEN, request)
        );

        assertEquals("xmlUid", thrown.getField(), "the extra, not the absent abhaNumber");
        assertTrue(thrown.getMessage().contains("does not belong"), thrown.getMessage());

        verifyNoInteractions(abdmBenefitSearchGateway);
    }

    /** Two citizens named at once is refused rather than resolved — as on the link calls. */
    @Test
    void shouldRefuseAnAbhaNumberSentAlongsideAnXmlUid() {

        BenefitSearchRequest request = request(BenefitSearchIdentifier.XML_UID);
        request.setAbhaNumber(ABHA_NUMBER);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitSearchService.search(SESSION_TOKEN, request)
        );

        assertEquals("abhaNumber", thrown.getField());
        assertTrue(thrown.getMessage().contains("which citizen you meant"), thrown.getMessage());

        verifyNoInteractions(abdmBenefitSearchGateway);
    }

    /** Each identifier's own field is required when it is the one chosen. */
    @ParameterizedTest
    @EnumSource(BenefitSearchIdentifier.class)
    void shouldRequireTheFieldItsIdentifierNames(BenefitSearchIdentifier identifier) {

        BenefitSearchRequest request = new BenefitSearchRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(identifier);
        // and nothing else at all

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitSearchService.search(SESSION_TOKEN, request)
        );

        String expected = identifier == BenefitSearchIdentifier.ABHA_NUMBER ? "abhaNumber" : "xmlUid";

        assertEquals(expected, thrown.getField());

        verifyNoInteractions(abdmBenefitSearchGateway);
    }

    /** The by-number GET has nothing to cross-check: the number is the whole request. */
    @Test
    void shouldPassTheByNumberSearchStraightThrough() {

        benefitSearchService.searchByAbhaNumber(SESSION_TOKEN, ABHA_NUMBER);

        verify(abdmBenefitSearchGateway).searchByAbhaNumber(SESSION_TOKEN, ABHA_NUMBER);
    }

    private BenefitSearchRequest request(BenefitSearchIdentifier identifier) {

        BenefitSearchRequest request = new BenefitSearchRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(identifier);

        switch (identifier) {
            case ABHA_NUMBER -> request.setAbhaNumber(ABHA_NUMBER);
            case XML_UID -> request.setXmlUid(XML_UID);
        }

        return request;
    }
}
