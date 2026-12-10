package com.maestria.kaffehaus.gateway.Application.Salud;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.maestria.kaffehaus.gateway.Application.Servicios;

public class SaludAgregadaResponse {
    public static final String DISPONIBLE = "UP";
    public static final String DEGRADADO = "DEGRADADO";
    public static final String NO_DISPONIBLE = "DOWN";

    private final String estado;
    private final Map<String, String> servicios;

    private SaludAgregadaResponse(String estado, Map<String, String> servicios) {
        this.estado = estado;
        this.servicios = Collections.unmodifiableMap(new LinkedHashMap<>(servicios));
    }

    public static SaludAgregadaResponse crear(Map<String, Boolean> disponibles) {
        Map<String, String> servicios = new LinkedHashMap<>();
        disponibles.forEach((servicio, disponible) -> servicios.put(servicio, disponible ? DISPONIBLE : NO_DISPONIBLE));
        boolean todoArriba = disponibles.values().stream().allMatch(Boolean::booleanValue);
        boolean algunServicioArriba = disponibles.entrySet().stream()
                .anyMatch(componente -> Servicios.TODOS.contains(componente.getKey()) && componente.getValue());
        String estado = todoArriba ? DISPONIBLE : algunServicioArriba ? DEGRADADO : NO_DISPONIBLE;
        return new SaludAgregadaResponse(estado, servicios);
    }

    public boolean estaCaido() {
        return NO_DISPONIBLE.equals(estado);
    }

    public String getEstado() {return estado;}
    public Map<String, String> getServicios() {return servicios;}
}
