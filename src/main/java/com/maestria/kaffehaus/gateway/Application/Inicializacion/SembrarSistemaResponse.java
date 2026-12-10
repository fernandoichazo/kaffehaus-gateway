package com.maestria.kaffehaus.gateway.Application.Inicializacion;

import java.util.List;

public final class SembrarSistemaResponse {

    private final List<String> creados;
    private final List<String> existentes;
    private final List<String> fallidos;
    private final ResultadoDeSiembra rechazo;

    private SembrarSistemaResponse(List<String> creados, List<String> existentes, List<String> fallidos, ResultadoDeSiembra rechazo) {
        this.creados = List.copyOf(creados);
        this.existentes = List.copyOf(existentes);
        this.fallidos = List.copyOf(fallidos);
        this.rechazo = rechazo;
    }

    public static SembrarSistemaResponse crear(List<String> creados, List<String> existentes, List<String> fallidos) {
        return new SembrarSistemaResponse(creados, existentes, fallidos, null);
    }

    public static SembrarSistemaResponse rechazada(ResultadoDeSiembra rechazo) {
        return new SembrarSistemaResponse(List.of(), List.of(), List.of(), rechazo);
    }

    public boolean fueRechazada() {
        return rechazo != null;
    }

    public boolean estaCompleta() {
        return rechazo == null && fallidos.isEmpty();
    }

    public List<String> getCreados() {return creados;}
    public List<String> getExistentes() {return existentes;}
    public List<String> getFallidos() {return fallidos;}
    public ResultadoDeSiembra getRechazo() {return rechazo;}
}
