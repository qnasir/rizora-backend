package com.rizora.core.modules.abdm.m1.findabha.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaChallengeRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaVerifyRequest;
import com.rizora.core.modules.abdm.m1.findabha.gateway.AbdmFindAbhaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class FindAbhaService {

    private final AbdmFindAbhaGateway abdmFindAbhaGateway;

    /**
     * Finds the ABHAs on a mobile number. Every field's shape is already settled by the annotations on
     * {@link FindAbhaSearchRequest}.
     */
    public JsonNode search(String sessionToken, FindAbhaSearchRequest request) {

        return abdmFindAbhaGateway.search(sessionToken, request);
    }

    /**
     * Opens the challenge on the chosen ABHA. Every field's shape is already settled by the annotations
     * on {@link FindAbhaChallengeRequest}.
     */
    public JsonNode requestChallenge(String sessionToken, FindAbhaChallengeRequest request) {

        return abdmFindAbhaGateway.requestChallenge(sessionToken, request);
    }

    /** Answers the challenge, once the credential offered actually matches the method. */
    public JsonNode verify(String sessionToken, FindAbhaVerifyRequest request) {

        validateCredentialMatchesMethod(request);

        return abdmFindAbhaGateway.verify(sessionToken, request);
    }

    /**
     * One request carries both an {@code otp} and a {@code pid}, and only one of them belongs. Which is
     * decided by the method, so the mismatch can be caught here — with a message naming the field.
     * <p>
     * Worth catching rather than letting through: ABDM's rejection for a missing OTP inside a correctly
     * shaped body says nothing about which field was wrong, and a caller who sent a fingerprint under
     * {@code MOBILE_OTP} would be reading about a bad OTP they never sent.
     */
    private void validateCredentialMatchesMethod(FindAbhaVerifyRequest request) {

        FindAbhaAuthMethod method = request.getAuthMethod();

        boolean hasOtp = StringUtils.hasText(request.getOtp());
        boolean hasPid = StringUtils.hasText(request.getPid());

        // The credential that does not belong is reported before the one that is missing, and the order
        // matters. A caller who sends a pid under MOBILE_OTP has almost certainly picked the wrong
        // method, not forgotten a code — telling them "otp is required" would be true and useless.

        if (method.isOtp()) {

            if (hasPid) {
                throw new InvalidRequestException(
                        "pid",
                        "pid does not belong with authMethod " + method
                                + " — that method is answered with an otp. Send a device capture only"
                                + " with FINGERPRINT, FACE or IRIS"
                );
            }

            if (!hasOtp) {
                throw new InvalidRequestException(
                        "otp",
                        "otp is required when authMethod is " + method
                                + " — the 6-digit code sent to the citizen"
                );
            }

            return;
        }

        if (hasOtp) {
            throw new InvalidRequestException(
                    "otp",
                    "otp does not belong with authMethod " + method
                            + " — that method is answered with a device capture, and no code is sent"
                            + " to the citizen at all"
            );
        }

        if (!hasPid) {
            throw new InvalidRequestException(
                    "pid",
                    "pid is required when authMethod is " + method
                            + " — the PID block from the device, exactly as it produced it"
            );
        }
    }
}
