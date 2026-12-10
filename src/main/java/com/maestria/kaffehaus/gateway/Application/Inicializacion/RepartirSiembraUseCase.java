package com.maestria.kaffehaus.gateway.Application.Inicializacion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.maestria.kaffehaus.gateway.Application.Servicios;

@Service
public class RepartirSiembraUseCase {

    private final ISembradorDeServicio sembradorDeServicio;

    public RepartirSiembraUseCase(ISembradorDeServicio sembradorDeServicio) {
        this.sembradorDeServicio = sembradorDeServicio;
    }

    public SembrarSistemaResponse execute(String autorizacion) {
        Map<String, List<String>> serviciosPorDestino = new LinkedHashMap<>();
        for (String servicio : Servicios.TODOS) {
            serviciosPorDestino.computeIfAbsent(sembradorDeServicio.destinoDe(servicio), destino -> new ArrayList<>()).add(servicio);
        }

        Set<String> creados = new LinkedHashSet<>();
        Set<String> existentes = new LinkedHashSet<>();
        List<String> fallidos = new ArrayList<>();
        for (List<String> servicios : serviciosPorDestino.values()) {
            ResultadoDeSiembra resultado = sembradorDeServicio.sembrar(servicios.get(0), autorizacion);
            if (resultado.fueRechazado()) {
                return SembrarSistemaResponse.rechazada(resultado);
            }
            if (!resultado.esExitoso()) {
                fallidos.addAll(servicios);
                continue;
            }
            creados.addAll(resultado.getCreados());
            existentes.addAll(resultado.getExistentes());
        }
        return SembrarSistemaResponse.crear(new ArrayList<>(creados), new ArrayList<>(existentes), fallidos);
    }
}
