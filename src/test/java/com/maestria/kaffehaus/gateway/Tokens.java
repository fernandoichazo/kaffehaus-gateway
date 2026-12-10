package com.maestria.kaffehaus.gateway;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

public final class Tokens {

    public static final String EMISOR = "http://keycloak-de-prueba/realms/kaffehaus";
    public static final String AUDIENCIA = "kaffehaus-api";
    public static final String RUTA_DE_CLAVES = "/realms/kaffehaus/protocol/openid-connect/certs";
    public static final String RUTA_DE_SALUD = "/health/ready";
    public static final KeyPair CLAVES = generar();
    public static final KeyPair OTRAS_CLAVES = generar();
    private static final String ID_DE_CLAVE = "clave-de-prueba";
    public static final String JWKS = new JWKSet(new RSAKey.Builder((RSAPublicKey) CLAVES.getPublic())
            .keyID(ID_DE_CLAVE).build()).toString();

    private Tokens() {}

    private static KeyPair generar() {
        try {
            KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
            generador.initialize(2048);
            return generador.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static String acceso() {
        return firmado(CLAVES, EMISOR, AUDIENCIA, Instant.now().plusSeconds(300));
    }

    public static String firmado(KeyPair claves, String emisor, String audiencia, Instant vence) {
        return firmar(new RSASSASigner((RSAPrivateKey) claves.getPrivate()), JWSAlgorithm.RS256, emisor, audiencia, vence);
    }

    public static String hmac() {
        try {
            return firmar(new MACSigner("secreto-de-pruebas-con-mas-de-32-caracteres-0123".getBytes(StandardCharsets.UTF_8)),
                    JWSAlgorithm.HS256, EMISOR, AUDIENCIA, Instant.now().plusSeconds(300));
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String firmar(JWSSigner firmante, JWSAlgorithm algoritmo, String emisor, String audiencia, Instant vence) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(emisor)
                .subject("sub-keycloak")
                .audience(audiencia)
                .claim("id_usuario", "33333333-3333-3333-3333-333333333333")
                .claim("roles", List.of("Administrador"))
                .issueTime(Date.from(Instant.now().minusSeconds(5)))
                .expirationTime(Date.from(vence))
                .build();
        try {
            SignedJWT token = new SignedJWT(new JWSHeader.Builder(algoritmo).type(JOSEObjectType.JWT).keyID(ID_DE_CLAVE).build(), claims);
            token.sign(firmante);
            return token.serialize();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
