package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressVerifyRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.gateway.AbdmAbhaAddressLoginGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AbhaAddressVerificationService {

    private final AbdmAbhaAddressLoginGateway abdmAbhaAddressLoginGateway;

    /**
     * Asks which ways this address can be proved. Every field's shape is already settled by the
     * annotations on {@link AbhaAddressRequest}.
     */
    public JsonNode searchAuthMethods(String sessionToken, AbhaAddressRequest request) {

        return abdmAbhaAddressLoginGateway.searchAuthMethods(sessionToken, request);
    }

    /**
     * Opens the challenge. Every field's shape is already settled by the annotations on
     * {@link AbhaAddressSendOtpRequest}.
     */
    public JsonNode sendOtp(String sessionToken, AbhaAddressSendOtpRequest request) {

        return abdmAbhaAddressLoginGateway.sendOtp(sessionToken, request);
    }

    /** Answers the challenge, once the credential offered actually matches the method. */
    public JsonNode verify(String sessionToken, AbhaAddressVerifyRequest request) {

        validateCredentialMatchesMethod(request);

        return abdmAbhaAddressLoginGateway.verify(sessionToken, request);
    }

    /** Reads the health record behind the address. Needs the citizen's token as well as ours. */
    public JsonNode getProfile(String sessionToken, String abhaToken) {

        return abdmAbhaAddressLoginGateway.getProfile(sessionToken, abhaToken);
    }

    /** Downloads the PHR card — an image, not JSON. */
    public AbdmBinaryResponse downloadCard(String sessionToken, String abhaToken) {

        return abdmAbhaAddressLoginGateway.downloadCard(sessionToken, abhaToken);
    }

    /** Downloads the PHR QR code — an image, not JSON. */
    public AbdmBinaryResponse downloadQrCode(String sessionToken, String abhaToken) {

        return abdmAbhaAddressLoginGateway.downloadQrCode(sessionToken, abhaToken);
    }

    /**
     * One request carries both an {@code otp} and a {@code pid}, and only one of them belongs. Which is
     * decided by the method, so the mismatch is caught here — with a message naming the field.
     * <p>
     * The credential that does <em>not</em> belong is reported before the one that is missing, and the
     * order matters: a caller who sends a pid under an OTP method has almost certainly picked the wrong
     * method, not forgotten a code. Telling them "otp is required" would be true and useless.
     */
    private void validateCredentialMatchesMethod(AbhaAddressVerifyRequest request) {

        AbhaAddressAuthMethod method = request.getAuthMethod();

        boolean hasOtp = StringUtils.hasText(request.getOtp());
        boolean hasPid = StringUtils.hasText(request.getPid());

        if (method.isOtp()) {

            if (hasPid) {
                throw new InvalidRequestException(
                        "pid",
                        "pid does not belong with authMethod " + method
                                + " — that method is answered with an otp. Send a device capture only"
                                + " with a biometric method"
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
