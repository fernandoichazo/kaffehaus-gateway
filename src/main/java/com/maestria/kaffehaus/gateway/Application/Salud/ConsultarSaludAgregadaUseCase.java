package com.maestria.kaffehaus.gateway.Application.Salud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import com.maestria.kaffehaus.gateway.Application.Servicios;

@Service
public class ConsultarSaludAgregadaUseCase {

    private final IVerificadorDeServicio verificadorDeServicio;

    public ConsultarSaludAgregadaUseCase(IVerificadorDeServicio verificadorDeServicio) {
        this.verificadorDeServicio = verificadorDeServicio;
    }

    public SaludAgregadaResponse execute() {
        Map<String, CompletableFuture<Boolean>> consultas = new LinkedHashMap<>();
        for (String servicio : Servicios.COMPONENTES_DE_SALUD) {
            consultas.put(servicio, CompletableFuture.supplyAsync(() -> verificadorDeServicio.estaDisponible(servicio)));
        }
        Map<String, Boolean> disponibles = new LinkedHashMap<>();
        consultas.forEach((servicio, consulta) -> disponibles.put(servicio, consulta.exceptionally(error -> false).join()));
        return SaludAgregadaResponse.crear(disponibles);
    }
}
