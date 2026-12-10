package com.maestria.kaffehaus.gateway.Application.Inicializacion;

public interface ISembradorDeServicio {
    String destinoDe(String servicio);

    ResultadoDeSiembra sembrar(String servicio, String autorizacion);
}
