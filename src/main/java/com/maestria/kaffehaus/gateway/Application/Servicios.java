package com.maestria.kaffehaus.gateway.Application;

import java.util.List;

public final class Servicios {

    public static final String IDENTIDAD = "identidad";
    public static final String INVENTARIO = "inventario";
    public static final String VENTAS = "ventas";
    public static final String KEYCLOAK = "keycloak";
    public static final List<String> TODOS = List.of(IDENTIDAD, INVENTARIO, VENTAS);
    public static final List<String> COMPONENTES_DE_SALUD = List.of(IDENTIDAD, INVENTARIO, VENTAS, KEYCLOAK);

    private Servicios() {}
}
