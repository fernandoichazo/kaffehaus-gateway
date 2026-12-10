package com.maestria.kaffehaus.gateway.Application.Salud;

public interface IVerificadorDeServicio {
    boolean estaDisponible(String servicio);
}
