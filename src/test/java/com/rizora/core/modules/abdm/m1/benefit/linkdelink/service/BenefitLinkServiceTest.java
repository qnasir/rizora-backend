package com.rizora.core.modules.abdm.m1.benefit.linkdelink.service;

import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitAction;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request.BenefitLinkRequest;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.gateway.AbdmBenefitLinkGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Everything here is about one question: <em>which citizen did the hospital mean?</em>
 * <p>
 * Three identifiers can arrive on one request and only one belongs. Getting that wrong does not fail —
 * it links or de-links the wrong person and answers 200. So a request that names two citizens is refused
 * rather than resolved, and these tests pin the refusal.
 */
@ExtendWith(MockitoExtension.class)
class BenefitLinkServiceTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String BENEFIT_NAME = "PMJAY";
    private static final String ABHA_NUMBER = "91123412341234";
    private static final String XML_UID = "uid-from-offline-ekyc-xml";
    private static final String NO_CITIZEN_TOKEN = null;

    @Mock
    private AbdmBenefitLinkGateway abdmBenefitLinkGateway;

    @InjectMocks
    private BenefitLinkService benefitLinkService;

    @Captor
    private ArgumentCaptor<BenefitAction> actionCaptor;

    /**
     * The action is decided by which method was called, never by the body — that is the whole reason
     * link and de-link are separate endpoints rather than a field a caller can typo.
     */
    @Test
    void shouldCarryTheActionFromTheEndpointThatWasCalled() {

        benefitLinkService.link(SESSION_TOKEN, ABHA_TOKEN, request(BenefitIdentifier.ABHA_TOKEN));
        benefitLinkService.deLink(SESSION_TOKEN, ABHA_TOKEN, request(BenefitIdentifier.ABHA_TOKEN));

        verify(abdmBenefitLinkGateway, org.mockito.Mockito.times(2))
                .linkOrDelink(any(), any(), actionCaptor.capture(), any());

        assertEquals(
                java.util.List.of(BenefitAction.LINK, BenefitAction.DE_LINK),
                actionCaptor.getAllValues(),
                "link() must never de-link, and de-link() must never link"
        );
    }

    /** Each identifier's own field is enough, and the request goes through untouched. */
    @ParameterizedTest
    @EnumSource(BenefitIdentifier.class)
    void shouldAcceptARequestCarryingExactlyTheIdentificationItsIdentifierCallsFor(
            BenefitIdentifier identifier
    ) {

        String abhaToken = identifier == BenefitIdentifier.ABHA_TOKEN ? ABHA_TOKEN : NO_CITIZEN_TOKEN;
        BenefitLinkRequest request = request(identifier);

        benefitLinkService.link(SESSION_TOKEN, abhaToken, request);

        verify(abdmBenefitLinkGateway)
                .linkOrDelink(eq(SESSION_TOKEN), eq(abhaToken), eq(BenefitAction.LINK), eq(request));
    }

    /**
     * <strong>Two citizens named, so no call is made.</strong> An ABHA number beside the citizen's own
     * token is not a request we can safely interpret: ABDM might act on either, and the two are different
     * people. The gateway must never see it.
     */
    @Test
    void shouldRefuseAnAbhaNumberSentAlongsideTheCitizensOwnToken() {

        BenefitLinkRequest request = request(BenefitIdentifier.ABHA_NUMBER);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitLinkService.link(SESSION_TOKEN, ABHA_TOKEN, request)
        );

        assertEquals("X-ABHA-Token", thrown.getField(), "name the header they should not have sent");
        assertTrue(
                thrown.getMessage().contains("which citizen you meant"),
                "say why it is refused rather than resolved: " + thrown.getMessage()
        );

        verifyNoInteractions(abdmBenefitLinkGateway);
    }

    /**
     * The extra is reported before the missing one, as everywhere else in Rizora. A caller who sent an
     * xmlUid under {@code ABHA_NUMBER} picked the wrong identifier; telling them "abhaNumber is required"
     * would be true, and would send them looking for a field they deliberately did not send.
     */
    @Test
    void shouldReportTheCredentialThatDoesNotBelongBeforeTheOneThatIsMissing() {

        BenefitLinkRequest request = new BenefitLinkRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(BenefitIdentifier.ABHA_NUMBER);
        request.setXmlUid(XML_UID);
        // and no abhaNumber at all — so both rules are broken, and the order of the complaint matters

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitLinkService.link(SESSION_TOKEN, NO_CITIZEN_TOKEN, request)
        );

        assertEquals("xmlUid", thrown.getField(), "the extra, not the absent abhaNumber");
        assertTrue(thrown.getMessage().contains("does not belong"), thrown.getMessage());

        verifyNoInteractions(abdmBenefitLinkGateway);
    }

    /**
     * The citizen's token is the identification for {@code ABHA_TOKEN}, so its absence leaves the call
     * naming nobody — the body carries no identifier on that path by design.
     */
    @Test
    void shouldRequireTheCitizensTokenWhenItIsWhatIdentifiesThem() {

        BenefitLinkRequest request = request(BenefitIdentifier.ABHA_TOKEN);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitLinkService.link(SESSION_TOKEN, NO_CITIZEN_TOKEN, request)
        );

        assertEquals("X-ABHA-Token", thrown.getField(), "name the header, not a body field they never sent");

        verifyNoInteractions(abdmBenefitLinkGateway);
    }

    /** Each identifier's own field is required when it is the one chosen. */
    @Test
    void shouldRequireTheXmlUidWhenItIsTheIdentifier() {

        BenefitLinkRequest request = new BenefitLinkRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(BenefitIdentifier.XML_UID);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitLinkService.link(SESSION_TOKEN, NO_CITIZEN_TOKEN, request)
        );

        assertEquals("xmlUid", thrown.getField());

        verifyNoInteractions(abdmBenefitLinkGateway);
    }

    /** De-link is validated exactly as link is — it is the same body, and the destructive one. */
    @Test
    void shouldValidateDeLinkAsStrictlyAsLink() {

        BenefitLinkRequest request = request(BenefitIdentifier.XML_UID);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> benefitLinkService.deLink(SESSION_TOKEN, ABHA_TOKEN, request)
        );

        assertEquals("X-ABHA-Token", thrown.getField());

        verifyNoInteractions(abdmBenefitLinkGateway);
    }

    private BenefitLinkRequest request(BenefitIdentifier identifier) {

        BenefitLinkRequest request = new BenefitLinkRequest();
        request.setBenefitName(BENEFIT_NAME);
        request.setIdentifier(identifier);

        switch (identifier) {
            case ABHA_NUMBER -> request.setAbhaNumber(ABHA_NUMBER);
            case XML_UID -> request.setXmlUid(XML_UID);
            case ABHA_TOKEN -> { /* the token in the header is the identification */ }
        }

        return request;
    }
}
