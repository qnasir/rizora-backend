package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris.dto.request.IrisLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway.AbdmAbhaNumberLoginGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Verification by ABHA number, proved with an iris scan matched against UIDAI.
 * <p>
 * The method is named once, here, and both halves of the flow are handed the same one — which is what
 * guarantees the capture is checked under the scope its transaction was opened with.
 */
@Service
@RequiredArgsConstructor
public class AbhaNumberIrisService {

    private static final AbhaNumberLoginMethod METHOD = AbhaNumberLoginMethod.IRIS;

    private final AbdmAbhaNumberLoginGateway abdmAbhaNumberLoginGateway;

    /**
     * Opens the login and gets a transaction back. Every field's shape is already settled by the
     * annotations on {@link AbhaNumberRequest}.
     */
    public JsonNode requestLogin(String sessionToken, AbhaNumberRequest request) {

        return abdmAbhaNumberLoginGateway.requestLogin(sessionToken, METHOD, request);
    }

    /**
     * Closes the login with the iris scan. Every field's shape is already settled by the annotations on
     * {@link IrisLoginRequest}.
     */
    public JsonNode verifyIris(String sessionToken, IrisLoginRequest request) {

        return abdmAbhaNumberLoginGateway.verifyIris(sessionToken, METHOD, request);
    }
}
