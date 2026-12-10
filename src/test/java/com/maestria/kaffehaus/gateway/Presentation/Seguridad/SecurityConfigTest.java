package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SecurityConfigTest {

    @Test
    void elComodinASecasNoSePermite() {
        assertThrows(IllegalStateException.class, () -> SecurityConfig.fuenteCors(new String[] {"*"}));
        assertThrows(IllegalStateException.class, () -> SecurityConfig.fuenteCors(new String[] {"http://localhost:[*]", " * "}));
    }

    @Test
    void sinOrigenesNoArranca() {
        assertThrows(IllegalStateException.class, () -> SecurityConfig.fuenteCors(new String[] {" "}));
        assertThrows(IllegalStateException.class, () -> SecurityConfig.fuenteCors(null));
    }

    @Test
    void admitePatronesAcotados() {
        assertDoesNotThrow(() -> SecurityConfig.fuenteCors(new String[] {"http://localhost:[*]", "https://*.kaffehaus.com"}));
    }

    @Test
    void sinLaConfiguracionDeKeycloakNoArranca() {
        assertThrows(IllegalStateException.class, () -> DecodificadorDeTokens.remoto("", "http://k/realms/kaffehaus", "kaffehaus-api"));
        assertThrows(IllegalStateException.class, () -> DecodificadorDeTokens.remoto("no es una url", "http://k/realms/kaffehaus", "kaffehaus-api"));
        assertThrows(IllegalStateException.class, () -> DecodificadorDeTokens.remoto("http://k/certs", " ", "kaffehaus-api"));
        assertThrows(IllegalStateException.class, () -> DecodificadorDeTokens.remoto("http://k/certs", "http://k/realms/kaffehaus", null));
    }
}
