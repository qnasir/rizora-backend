package com.rizora.core.modules.abdm.m1.benefit.childabha.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.abdm.AbdmChildProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.CreateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.UpdateChildAbhaRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Translates the child-ABHA calls into ABDM's. Responses go back to the caller untouched.
 * <p>
 * <strong>Three calls that disagree about who the citizen is.</strong> Reading them together is the only
 * way this module makes sense:
 * <ul>
 *   <li><em>list</em> and <em>create</em> identify the <strong>parent</strong>, by their ABHA token. The
 *       child has no identity yet — that is the whole point of the create call.</li>
 *   <li><em>update</em> identifies the <strong>child</strong>, by an ABHA number in the body, and sends
 *       <strong>no citizen token at all</strong>. Not the parent's, not the child's.</li>
 * </ul>
 * So the parent's token is not "the token for this module". It is the token for two of its three calls,
 * and sending it on the third would be sending an identification ABDM did not ask for on a call that
 * already names its subject.
 * <p>
 * Nothing in this module is encrypted. Not the child's details, not the ABHA number on the update. There
 * is no Aadhaar anywhere in it.
 */
@Component
@RequiredArgsConstructor
public class AbdmChildAbhaGateway {

    /** ABDM's, and a string rather than a JSON boolean — {@code "true"}, quoted. Copied as they have it. */
    private static final String PARENT_CONSENT_GIVEN = "true";

    private final AbdmClient abdmClient;

    /**
     * Lists the children enrolled under the parent whose token this carries.
     * <p>
     * A GET with no parameters: the parent's token <em>is</em> the query. There is nothing to say beyond
     * "whose children", and the token already says it.
     */
    public JsonNode listChildren(String sessionToken, String parentAbhaToken, String benefitName) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_PROFILE_CHILDREN,
                AbdmTokens.sessionAndAbha(sessionToken, parentAbhaToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME_HYPHENATED, benefitName),
                JsonNode.class
        );
    }

    /**
     * Creates the child's ABHA, under the parent whose token this carries.
     * <p>
     * The same endpoint an ordinary Aadhaar enrolment posts to, with {@code authMethods: ["child"]} — and
     * a block that authenticates nobody. The parent's token in {@code X-token} is the entire authority for
     * the call.
     * <p>
     * We encrypt nothing, because there is nothing here to encrypt: no Aadhaar, no OTP, no capture. If
     * that feels wrong beside the other five enrolments on this endpoint, it is because the child is the
     * one citizen ABDM lets you create without proving anything about them.
     */
    public JsonNode createChild(
            String sessionToken,
            String parentAbhaToken,
            CreateChildAbhaRequest request
    ) {

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byChild(
                new AbdmEnrolByAadhaarRequest.Child(
                        request.getName(),
                        request.getGender(),
                        request.getDayOfBirth(),
                        request.getMonthOfBirth(),
                        request.getYearOfBirth(),
                        request.getPassword(),
                        request.getProfilePhoto(),
                        PARENT_CONSENT_GIVEN
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, parentAbhaToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME_HYPHENATED, request.getBenefitName()),
                JsonNode.class
        );
    }

    /**
     * Corrects the child's details.
     * <p>
     * <strong>No citizen token goes with this one.</strong> ABDM's sample sends none, and the child is
     * named by the ABHA number in the body instead. Forwarding the parent's token here would be adding a
     * second answer to a question the body has already answered — the same hazard the benefit link calls
     * are guarded against, and the reason the parent's token never reaches this method at all.
     * <p>
     * A PATCH, not a POST: ABDM enforces the verb on this path, and a POST to it is rejected.
     */
    public JsonNode updateChild(String sessionToken, UpdateChildAbhaRequest request) {

        AbdmChildProfileUpdateRequest abdmRequest = new AbdmChildProfileUpdateRequest(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                request.getDob(),
                request.getName(),
                request.getGender()
        );

        return abdmClient.patch(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                Map.of(AbdmHeaders.ABDM_BENEFIT_NAME_HYPHENATED, request.getBenefitName()),
                JsonNode.class
        );
    }
}
