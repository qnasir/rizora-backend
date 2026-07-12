package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.dto.request.VerifyPasswordRequest;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginSearchRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates a verification-by-password into ABDM's calls. Responses go back untouched.
 * <p>
 * Its own gateway rather than another method on the OTP one, because almost nothing lines up: there is
 * no OTP endpoint, no {@code otpSystem}, no {@code loginHint}, and no transaction. Bending
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod} to fit would
 * have meant a null OTP system on one constant and a branch to skip it — an enum that lies about half
 * its members. The two flows only meet at {@code profile/login/verify}, and that body is already shared.
 */
@Component
@RequiredArgsConstructor
public class AbdmAbhaNumberPasswordGateway {

    /** Only the verify half carries a scope — the search has no body but the number. */
    private static final List<String> SCOPE =
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.PASSWORD_VERIFY);

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Looks the ABHA up by its number, before the citizen proves anything.
     * <p>
     * Nothing is encrypted here — ABDM has to read the number to find the account. That makes this the
     * one call in the ABHA-number flows where a wrong number format is reported as a wrong number format
     * rather than as a missing citizen.
     */
    public JsonNode search(String sessionToken, AbhaNumberRequest request) {

        AbdmLoginSearchRequest abdmRequest = new AbdmLoginSearchRequest(
                AbhaNumberFormat.forAbdm(request.getAbhaNumber())
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_SEARCH,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Verifies the password and, if it is right, gets the citizen's ABHA token back.
     * <p>
     * The two values in the block are handled differently, and backwards is the easy mistake: the ABHA
     * number goes in <strong>plaintext</strong> so ABDM can find the account, and only the
     * <strong>password</strong> is encrypted. Encrypting both would leave ABDM unable to tell whose
     * password it was being asked to check.
     * <p>
     * Same endpoint as the OTP verify — only the auth block differs, which is why the body is a shared
     * record with a factory per method rather than one record full of nulls.
     */
    public JsonNode verifyPassword(String sessionToken, VerifyPasswordRequest request) {

        String encryptedPassword = abdmEncryptionService.encrypt(request.getPassword(), sessionToken);

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byPassword(
                SCOPE,
                new AbdmLoginVerifyRequest.Password(
                        AbhaNumberFormat.forAbdm(request.getAbhaNumber()),
                        encryptedPassword
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
