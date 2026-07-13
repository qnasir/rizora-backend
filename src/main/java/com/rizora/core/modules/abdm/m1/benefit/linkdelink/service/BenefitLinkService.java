package com.rizora.core.modules.abdm.m1.benefit.linkdelink.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitAction;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitIdentifier;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request.BenefitLinkRequest;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.gateway.AbdmBenefitLinkGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class BenefitLinkService {

    private final AbdmBenefitLinkGateway abdmBenefitLinkGateway;

    /** Attaches the ABHA to the scheme. */
    public JsonNode link(String sessionToken, String abhaToken, BenefitLinkRequest request) {

        return linkOrDelink(sessionToken, abhaToken, BenefitAction.LINK, request);
    }

    /** Takes the ABHA off the scheme. Same call as {@link #link}, one word apart on the wire. */
    public JsonNode deLink(String sessionToken, String abhaToken, BenefitLinkRequest request) {

        return linkOrDelink(sessionToken, abhaToken, BenefitAction.DE_LINK, request);
    }

    private JsonNode linkOrDelink(
            String sessionToken,
            String abhaToken,
            BenefitAction action,
            BenefitLinkRequest request
    ) {

        validateIdentificationMatchesIdentifier(abhaToken, request);

        return abdmBenefitLinkGateway.linkOrDelink(sessionToken, abhaToken, action, request);
    }

    /**
     * Three ways to name a citizen arrive on one request, and exactly one of them belongs — the
     * {@code identifier} says which. The other two must be absent.
     * <p>
     * <strong>Being strict about the extras is the point, not pedantry.</strong> A caller who sends an
     * ABHA number and also the citizen's token has told us to act on two different people, and there is
     * no reading of that request which is safe to guess at: linking the wrong citizen to a benefit scheme
     * is a real-world error on a real person's record, and it would come back a cheerful 200. So we
     * refuse rather than pick.
     * <p>
     * The credential that does <em>not</em> belong is reported before the one that is missing, as
     * elsewhere in Rizora: a caller who sent an xmlUid under {@code ABHA_NUMBER} has picked the wrong
     * identifier, not forgotten a field, and telling them "abhaNumber is required" would be true and
     * useless.
     */
    private void validateIdentificationMatchesIdentifier(String abhaToken, BenefitLinkRequest request) {

        BenefitIdentifier identifier = request.getIdentifier();

        boolean hasAbhaToken = StringUtils.hasText(abhaToken);
        boolean hasAbhaNumber = StringUtils.hasText(request.getAbhaNumber());
        boolean hasXmlUid = StringUtils.hasText(request.getXmlUid());

        switch (identifier) {

            case ABHA_TOKEN -> {
                rejectExtra(hasAbhaNumber, "abhaNumber", identifier);
                rejectExtra(hasXmlUid, "xmlUid", identifier);

                if (!hasAbhaToken) {
                    throw new InvalidRequestException(
                            AbdmHeaders.ABHA_TOKEN,
                            "is required when identifier is " + identifier
                                    + " — send the citizen's token, returned when their ABHA was created"
                                    + " or verified. It is what names the citizen on this call, so nothing"
                                    + " in the body does"
                    );
                }
            }

            case ABHA_NUMBER -> {
                rejectExtra(hasAbhaToken, AbdmHeaders.ABHA_TOKEN, identifier);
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
                rejectExtra(hasAbhaToken, AbdmHeaders.ABHA_TOKEN, identifier);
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

    /** One message for every wrong-identification case, so they cannot drift apart. */
    private void rejectExtra(boolean present, String field, BenefitIdentifier identifier) {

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
