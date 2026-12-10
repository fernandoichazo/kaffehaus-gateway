package com.maestria.kaffehaus.gateway.Infrastructure.Rutas;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.maestria.kaffehaus.gateway.Application.Servicios;

@Component
public class DestinosDeServicios {

    private final Map<String, String> destinos;

    public DestinosDeServicios(
            @Value("${gateway.servicios.identidad}") String identidad,
            @Value("${gateway.servicios.inventario}") String inventario,
            @Value("${gateway.servicios.ventas}") String ventas) {
        this.destinos = Map.of(
                Servicios.IDENTIDAD, sinBarraFinal(identidad),
                Servicios.INVENTARIO, sinBarraFinal(inventario),
                Servicios.VENTAS, sinBarraFinal(ventas));
    }

    private static String sinBarraFinal(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Falta la URL de un servicio (IDENTIDAD_URL, INVENTARIO_URL, VENTAS_URL)");
        }
        String limpia = url.trim();
        return limpia.endsWith("/") ? limpia.substring(0, limpia.length() - 1) : limpia;
    }

    public String de(String servicio) {
        String destino = destinos.get(servicio);
        if (destino == null) {
            throw new IllegalArgumentException("Servicio desconocido: " + servicio);
        }
        return destino;
    }
}
