package com.rizora.core.modules.abdm.m1.benefit.search.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.benefit.search.BenefitSearchIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.search.dto.request.BenefitSearchRequest;
import com.rizora.core.modules.abdm.m1.benefit.search.gateway.AbdmBenefitSearchGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class BenefitSearchService {

    private final AbdmBenefitSearchGateway abdmBenefitSearchGateway;

    /** Searches by an encrypted identifier — an ABHA number or an xmlUid. */
    public JsonNode search(String sessionToken, BenefitSearchRequest request) {

        validateIdentificationMatchesIdentifier(request);

        return abdmBenefitSearchGateway.search(sessionToken, request);
    }

    /**
     * Searches by ABHA number alone. Nothing to validate beyond the shape of the number, which the
     * controller's annotation has already settled.
     */
    public JsonNode searchByAbhaNumber(String sessionToken, String abhaNumber) {

        return abdmBenefitSearchGateway.searchByAbhaNumber(sessionToken, abhaNumber);
    }

    /**
     * Two identifiers can arrive and only one belongs. The same rule as the link calls, and for the same
     * reason — except that a wrong search is merely a wrong <em>answer</em>, where a wrong link is a
     * wrong <em>action</em>. Still refused rather than guessed at: an answer about the wrong citizen is
     * worse than no answer, because it looks like an answer.
     * <p>
     * The extra is reported before the missing one, as everywhere else in Rizora.
     */
    private void validateIdentificationMatchesIdentifier(BenefitSearchRequest request) {

        BenefitSearchIdentifier identifier = request.getIdentifier();

        boolean hasAbhaNumber = StringUtils.hasText(request.getAbhaNumber());
        boolean hasXmlUid = StringUtils.hasText(request.getXmlUid());

        switch (identifier) {

            case ABHA_NUMBER -> {
                rejectExtra(hasXmlUid, "xmlUid", identifier);

                if (!hasAbhaNumber) {
                    throw new InvalidRequestException(
                            "abhaNumber",
                            "abhaNumber is required when identifier is " + identifier
                                    + " — the citizen's 14-digit ABHA number"
                    );
                }
            }

            case XML_UID -> {
                rejectExtra(hasAbhaNumber, "abhaNumber", identifier);

                if (!hasXmlUid) {
                    throw new InvalidRequestException(
                            "xmlUid",
                            "xmlUid is required when identifier is " + identifier
                                    + " — the UID from your Aadhaar offline e-KYC XML"
                    );
                }
            }
        }
    }

    private void rejectExtra(boolean present, String field, BenefitSearchIdentifier identifier) {

        if (present) {
            throw new InvalidRequestException(
                    field,
                    field + " does not belong with identifier " + identifier
                            + " — that identifier names the citizen a different way, and sending two"
                            + " identifications means we cannot know which citizen you meant. Send only"
                            + " the one this identifier calls for"
            );
        }
    }
}
