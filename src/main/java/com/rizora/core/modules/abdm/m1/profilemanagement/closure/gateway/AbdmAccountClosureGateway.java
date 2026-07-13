package com.rizora.core.modules.abdm.m1.profilemanagement.closure.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.abdm.AbdmAccountClosureRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureVerifyRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The calls that end a citizen's ABHA — switching it off, or destroying it.
 * <p>
 * <strong>A separate gateway, on purpose.</strong> These bodies are a verify body with one extra field
 * ({@code reasons}) and one different word in the scope, on the same endpoint as every other profile
 * verify. They would have fitted into {@code AbdmProfileAccountOtpGateway} with a little bending — and then
 * the class that changes a citizen's email would also have been the class that can delete them, one enum
 * value apart.
 * <p>
 * Not worth the saved file. Look at what one word does on this endpoint:
 * <pre>
 *   re-kyc      → refresh the citizen's KYC
 *   de-activate → switch their ABHA off      (they can come back)
 *   delete      → destroy it                 (they cannot)
 * </pre>
 * Same path, same hint, same OTP system, same phone, same six digits. <strong>None of the three fails if
 * you pick wrong; ABDM answers 200 to all of them.</strong> So the closing scopes are assembled in one
 * place ({@link AccountClosureAction}), reached from this class alone, and chosen by which URL the hospital
 * called.
 * <p>
 * The <em>request</em> half of the OTP route is not here: sending a code is harmless, so it runs through
 * the ordinary account-OTP gateway like every other challenge.
 */
@Component
@RequiredArgsConstructor
public class AbdmAccountClosureGateway {

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Answers the OTP, and the account is closed — deactivated or deleted, as the action says.
     * <p>
     * The reasons are relayed as ABDM's {@code reasons} array, a top-level field beside {@code authData}
     * that no other verify body in this codebase has.
     */
    public JsonNode verifyOtpAndClose(
            String sessionToken,
            String abhaToken,
            AccountClosureAction action,
            ClosureVerifyRequest request
    ) {

        AbdmAccountClosureRequest abdmRequest = AbdmAccountClosureRequest.byOtp(
                action,
                new AbdmAccountClosureRequest.Otp(
                        request.getTxnId(),
                        abdmEncryptionService.encrypt(request.getOtp(), sessionToken)
                ),
                request.getReasons()
        );

        return post(sessionToken, abhaToken, abdmRequest);
    }

    /**
     * Closes the account on the strength of the citizen's password. One call, no transaction.
     * <p>
     * The password block here holds a single field, also called {@code password} — not the login body's
     * {@code ABHANumber} plus {@code password}, and not the change body's {@code oldPassword} plus
     * {@code newPassword}. Three blocks, one name, and all three send {@code authMethods: ["password"]}.
     */
    public JsonNode verifyPasswordAndClose(
            String sessionToken,
            String abhaToken,
            AccountClosureAction action,
            ClosureByPasswordRequest request
    ) {

        AbdmAccountClosureRequest abdmRequest = AbdmAccountClosureRequest.byPassword(
                action,
                new AbdmAccountClosureRequest.Password(
                        abdmEncryptionService.encrypt(request.getPassword(), sessionToken)
                ),
                request.getReasons()
        );

        return post(sessionToken, abhaToken, abdmRequest);
    }

    private JsonNode post(String sessionToken, String abhaToken, AbdmAccountClosureRequest abdmRequest) {

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }
}
