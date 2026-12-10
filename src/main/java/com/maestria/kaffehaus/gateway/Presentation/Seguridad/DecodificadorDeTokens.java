package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.List;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;

public final class DecodificadorDeTokens {

    private static final int MILISEGUNDOS_DE_CONEXION = 1000;
    private static final int MILISEGUNDOS_DE_LECTURA = 1000;
    private static final long MILISEGUNDOS_DE_CACHE = 15L * 60 * 1000;
    private static final long MILISEGUNDOS_DE_ESPERA_DE_REFRESCO = 2000;

    private DecodificadorDeTokens() {}

    public static JwtDecoder remoto(String urlDeClaves, String emisor, String audiencia) {
        DefaultResourceRetriever lector = new DefaultResourceRetriever(MILISEGUNDOS_DE_CONEXION, MILISEGUNDOS_DE_LECTURA);
        JWKSource<SecurityContext> fuente = JWKSourceBuilder.create(aUrl(urlDeClaves), lector)
                .cache(MILISEGUNDOS_DE_CACHE, MILISEGUNDOS_DE_ESPERA_DE_REFRESCO)
                .refreshAheadCache(true)
                .outageTolerantForever()
                .rateLimited(false)
                .build();
        return conFuente(fuente, emisor, audiencia);
    }

    public static JwtDecoder conFuente(JWKSource<SecurityContext> fuente, String emisor, String audiencia) {
        exigir(emisor, "seguridad.keycloak.emisor (KEYCLOAK_ISSUER)");
        exigir(audiencia, "seguridad.keycloak.audiencia (KEYCLOAK_AUDIENCIA)");

        DefaultJWTProcessor<SecurityContext> procesador = new DefaultJWTProcessor<>();
        procesador.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, fuente));
        procesador.setJWTClaimsSetVerifier((claims, contexto) -> {});

        NimbusJwtDecoder decodificador = new NimbusJwtDecoder(procesador);
        decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(emisor),
                validadorDeAudiencia(audiencia)));
        return decodificador;
    }

    static OAuth2TokenValidator<Jwt> validadorDeAudiencia(String audiencia) {
        OAuth2Error error = new OAuth2Error("invalid_token", "El token no esta dirigido a " + audiencia, null);
        return token -> {
            List<String> audiencias = token.getAudience();
            return audiencias != null && audiencias.contains(audiencia)
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(error);
        };
    }

    private static URL aUrl(String url) {
        exigir(url, "seguridad.keycloak.url-de-claves (KEYCLOAK_JWKS_URL)");
        try {
            return URI.create(url).toURL();
        } catch (MalformedURLException | IllegalArgumentException ex) {
            throw new IllegalStateException("KEYCLOAK_JWKS_URL no es una URL valida: " + url, ex);
        }
    }

    private static void exigir(String valor, String propiedad) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Falta la propiedad " + propiedad);
        }
    }
}
