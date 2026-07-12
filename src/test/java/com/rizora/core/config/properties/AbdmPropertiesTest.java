package com.rizora.core.config.properties;

import com.rizora.core.config.constants.AbdmHost;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("local")
class AbdmPropertiesTest {

    @Autowired
    private AbdmProperties abdmProperties;

    /** Enum-keyed maps bind by relaxed name; if that ever breaks, every ABDM call loses its host. */
    @Test
    void shouldBindABaseUrlForEveryHost() {

        assertEquals("https://dev.abdm.gov.in", abdmProperties.baseUrl(AbdmHost.GATEWAY));
        assertEquals("https://abhasbx.abdm.gov.in", abdmProperties.baseUrl(AbdmHost.ABHA));
    }

    @Test
    void shouldBindTheRemainingAbdmSettings() {

        assertEquals("sbx", abdmProperties.getCmId());
        assertEquals(
                AbdmProperties.PublicKeyProperties.Source.LOCAL,
                abdmProperties.getPublicKey().getSource()
        );
        assertEquals(24, abdmProperties.getPublicKey().getCacheTtl().toHours());
    }

    @Test
    void shouldFailLoudlyWhenAHostHasNoBaseUrl() {

        AbdmProperties empty = new AbdmProperties();

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> empty.baseUrl(AbdmHost.ABHA)
        );

        assertEquals(
                "Missing ABDM base URL for host ABHA. Configure abdm.base-urls.abha",
                thrown.getMessage()
        );
    }
}
