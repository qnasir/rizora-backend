package com.rizora.core.modules.abdm.m1.sessionandcert.service;

import com.rizora.core.common.crypto.RsaEncryptor;
import com.rizora.core.modules.abdm.m1.sessionandcert.dto.response.PublicKeyResponse;
import com.rizora.core.modules.abdm.shared.encryption.AbdmPublicKeyProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private static final String KEY_ALGORITHM = "RSA";

    private final AbdmPublicKeyProvider abdmPublicKeyProvider;

    public PublicKeyResponse getPublicKey(String sessionToken) {

        return new PublicKeyResponse(
                abdmPublicKeyProvider.publicKeyPem(sessionToken),
                KEY_ALGORITHM,
                RsaEncryptor.TRANSFORMATION
        );
    }
}
