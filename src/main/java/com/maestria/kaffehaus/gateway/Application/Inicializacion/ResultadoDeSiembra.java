package com.maestria.kaffehaus.gateway.Application.Inicializacion;

import java.util.List;

public final class ResultadoDeSiembra {

    private final int codigo;
    private final List<String> creados;
    private final List<String> existentes;
    private final String cuerpoDeError;

    private ResultadoDeSiembra(int codigo, List<String> creados, List<String> existentes, String cuerpoDeError) {
        this.codigo = codigo;
        this.creados = creados;
        this.existentes = existentes;
        this.cuerpoDeError = cuerpoDeError;
    }

    public static ResultadoDeSiembra exitoso(List<String> creados, List<String> existentes) {
        return new ResultadoDeSiembra(200, List.copyOf(creados), List.copyOf(existentes), null);
    }

    public static ResultadoDeSiembra rechazado(int codigo, String cuerpoDeError) {
        return new ResultadoDeSiembra(codigo, List.of(), List.of(), cuerpoDeError);
    }

    public static ResultadoDeSiembra noDisponible() {
        return new ResultadoDeSiembra(503, List.of(), List.of(), null);
    }

    public boolean esExitoso() {
        return codigo == 200;
    }

    public boolean fueRechazado() {
        return codigo >= 400 && codigo < 500;
    }

    public int getCodigo() {return codigo;}
    public List<String> getCreados() {return creados;}
    public List<String> getExistentes() {return existentes;}
    public String getCuerpoDeError() {return cuerpoDeError;}
}
