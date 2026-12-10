package com.maestria.kaffehaus.gateway.Infrastructure.Inicializacion;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.maestria.kaffehaus.gateway.Application.Inicializacion.ISembradorDeServicio;
import com.maestria.kaffehaus.gateway.Application.Inicializacion.ResultadoDeSiembra;
import com.maestria.kaffehaus.gateway.Infrastructure.Rutas.DestinosDeServicios;

import tools.jackson.databind.ObjectMapper;

@Component
public class SembradorDeServicioHttp implements ISembradorDeServicio {

    private static final String RUTA_DE_SIEMBRA = "/api/v1/seed";

    private final DestinosDeServicios destinos;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public SembradorDeServicioHttp(DestinosDeServicios destinos, ObjectMapper objectMapper) {
        this.destinos = destinos;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(HttpClientSettings.defaults()
                        .withConnectTimeout(Duration.ofSeconds(2))
                        .withReadTimeout(Duration.ofSeconds(60))))
                .build();
    }

    @Override
    public String destinoDe(String servicio) {
        return destinos.de(servicio);
    }

    @Override
    public ResultadoDeSiembra sembrar(String servicio, String autorizacion) {
        try {
            ResponseEntity<String> respuesta = restClient.post()
                    .uri(destinos.de(servicio) + RUTA_DE_SIEMBRA)
                    .headers(cabeceras -> {
                        if (autorizacion != null && !autorizacion.isBlank()) {
                            cabeceras.set(HttpHeaders.AUTHORIZATION, autorizacion);
                        }
                    })
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(estado -> true, (peticion, respuestaDeError) -> {})
                    .toEntity(String.class);
            int codigo = respuesta.getStatusCode().value();
            if (codigo >= 200 && codigo < 300) {
                return leerExito(respuesta.getBody());
            }
            if (codigo >= 400 && codigo < 500) {
                return ResultadoDeSiembra.rechazado(codigo, respuesta.getBody());
            }
            return ResultadoDeSiembra.noDisponible();
        } catch (RestClientException ex) {
            return ResultadoDeSiembra.noDisponible();
        }
    }

    private ResultadoDeSiembra leerExito(String cuerpo) {
        Map<?, ?> datos = cuerpo != null && !cuerpo.isBlank()
                ? objectMapper.readValue(cuerpo, Map.class)
                : Map.of();
        return ResultadoDeSiembra.exitoso(textos(datos.get("creados")), textos(datos.get("existentes")));
    }

    private static List<String> textos(Object valor) {
        if (!(valor instanceof List<?> lista)) {
            return List.of();
        }
        return lista.stream().map(String::valueOf).toList();
    }
}
