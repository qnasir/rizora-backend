package com.rizora.core.config.properties;

import com.rizora.core.config.constants.AbdmHost;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "abdm")
public class AbdmProperties {

    /** Base URL per ABDM host, bound from {@code abdm.base-urls.gateway}, {@code abdm.base-urls.abha}, ... */
    private Map<AbdmHost, String> baseUrls = new EnumMap<>(AbdmHost.class);

    /** Consent Manager id ABDM expects in the X-CM-ID header ("sbx" in sandbox). */
    private String cmId;

    private PublicKeyProperties publicKey = new PublicKeyProperties();

    public String baseUrl(AbdmHost host) {

        String baseUrl = baseUrls.get(host);

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(
                    "Missing ABDM base URL for host " + host
                            + ". Configure abdm.base-urls." + host.name().toLowerCase()
            );
        }

        return baseUrl;
    }

    /** Where the RSA public key we encrypt with comes from — bound from {@code abdm.public-key.*}. */
    @Getter
    @Setter
    public static class PublicKeyProperties {

        private Source source = Source.LOCAL;

        /** Only read when {@link Source#LOCAL}. Any Spring resource location works (classpath:, file:). */
        private String location = "classpath:abdm/abdm-public-key.pem";

        /** Only applies to {@link Source#REMOTE} — a bundled key never goes stale on us. */
        private Duration cacheTtl = Duration.ofHours(24);

        public enum Source {

            /** Read the key we ship in the repo. ABDM's certificate API is not reachable yet. */
            LOCAL,

            /** Fetch the key from ABDM's certificate API and cache it. Flip to this once it works. */
            REMOTE
        }
    }
}
