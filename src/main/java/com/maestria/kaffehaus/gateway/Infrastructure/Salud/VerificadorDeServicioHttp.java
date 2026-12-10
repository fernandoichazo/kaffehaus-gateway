package com.maestria.kaffehaus.gateway.Infrastructure.Salud;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.maestria.kaffehaus.gateway.Application.Servicios;
import com.maestria.kaffehaus.gateway.Application.Salud.IVerificadorDeServicio;
import com.maestria.kaffehaus.gateway.Infrastructure.Rutas.DestinosDeServicios;

@Component
public class VerificadorDeServicioHttp implements IVerificadorDeServicio {

    private static final String RUTA_DE_SALUD = "/api/v1/salud";
    private static final String DISPONIBLE = "UP";

    private static final String CAMPO_DE_ESTADO_DE_KEYCLOAK = "status";

    private final DestinosDeServicios destinos;
    private final String urlDeSaludDeKeycloak;
    private final RestClient restClient;

    public VerificadorDeServicioHttp(DestinosDeServicios destinos,
            @Value("${gateway.keycloak.salud}") String urlDeSaludDeKeycloak) {
        this.destinos = destinos;
        this.urlDeSaludDeKeycloak = urlDeSaludDeKeycloak;
        this.restClient = RestClient.builder()
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(HttpClientSettings.defaults()
                        .withConnectTimeout(Duration.ofSeconds(2))
                        .withReadTimeout(Duration.ofSeconds(3))))
                .build();
    }

    @Override
    public boolean estaDisponible(String servicio) {
        boolean esKeycloak = Servicios.KEYCLOAK.equals(servicio);
        try {
            Map<?, ?> salud = restClient.get()
                    .uri(esKeycloak ? urlDeSaludDeKeycloak : destinos.de(servicio) + RUTA_DE_SALUD)
                    .retrieve()
                    .onStatus(estado -> true, (peticion, respuesta) -> {})
                    .body(Map.class);
            return salud != null && DISPONIBLE.equals(salud.get(esKeycloak ? CAMPO_DE_ESTADO_DE_KEYCLOAK : "estado"));
        } catch (RestClientException ex) {
            return false;
        }
    }
}
