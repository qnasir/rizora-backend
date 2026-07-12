package com.rizora.core.common.crypto;

import com.rizora.core.common.exception.AbdmEncryptionException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * Turns whatever PEM text ABDM hands us into an RSA {@link PublicKey}.
 * <p>
 * ABDM has served this as a bare SubjectPublicKeyInfo block on some environments and as a
 * full X.509 certificate on others, so both are accepted rather than assuming one.
 */
@Component
public class RsaPublicKeyParser {

    private static final Pattern PEM_MARKER = Pattern.compile("-----(BEGIN|END)[^-]*-----");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public PublicKey parse(String pem) {

        if (pem == null || pem.isBlank()) {
            throw new AbdmEncryptionException("ABDM returned an empty public key");
        }

        String content = pem.trim();

        try {
            if (content.contains("BEGIN CERTIFICATE")) {
                return certificatePublicKey(content);
            }

            byte[] der = Base64.getDecoder().decode(stripToBase64(content));

            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));

        } catch (AbdmEncryptionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AbdmEncryptionException("Could not parse the RSA public key returned by ABDM", ex);
        }
    }

    private PublicKey certificatePublicKey(String pem) throws Exception {

        X509Certificate certificate = (X509Certificate) CertificateFactory
                .getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8)));

        return certificate.getPublicKey();
    }

    private String stripToBase64(String pem) {

        String withoutMarkers = PEM_MARKER.matcher(pem).replaceAll("");

        return WHITESPACE.matcher(withoutMarkers).replaceAll("");
    }
}
