package com.maestria.kaffehaus.gateway.Infrastructure.Rutas;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;

import java.io.IOException;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.function.RequestPredicate;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import com.maestria.kaffehaus.gateway.Application.Servicios;
import com.maestria.kaffehaus.gateway.Presentation.Seguridad.EscritorDeErrorHttp;

@Configuration
public class RutasConfig {

    public static final String PREFIJO = "/api/v1/";
    public static final String RUTAS_INTERNAS = "/api/v1/interno/**";

    static final List<String> IDENTIDAD = List.of("usuario", "rol", "operacion-identidad");
    static final List<String> INVENTARIO = List.of("categoria", "conversion", "estado-existencia", "existencia",
            "faltante-inventario", "lote", "movimiento", "produccion", "producto", "receta", "tipo", "tipo-movimiento",
            "unidad", "proveedor", "entidad", "operacion-inventario");
    static final List<String> VENTAS = List.of("articulo-venta", "cliente", "descuento", "estado-venta", "sesion-caja",
            "tipo-descuento", "tipo-pago", "venta", "pedido", "estado-pedido",
            "operacion-ventas");

    private final DestinosDeServicios destinos;
    private final EscritorDeErrorHttp escritorDeErrorHttp;

    public RutasConfig(DestinosDeServicios destinos, EscritorDeErrorHttp escritorDeErrorHttp) {
        this.destinos = destinos;
        this.escritorDeErrorHttp = escritorDeErrorHttp;
    }

    @Bean
    @Order(0)
    public RouterFunction<ServerResponse> rutasInternas() {
        return route("interno")
                .route(RequestPredicates.path(RUTAS_INTERNAS),
                        peticion -> escritorDeErrorHttp.respuesta(404, EscritorDeErrorHttp.TIPO_DOMINIO,
                                "La ruta '" + peticion.path() + "' no existe"))
                .build();
    }

    @Bean
    @Order(1)
    public RouterFunction<ServerResponse> rutasDeIdentidad() {
        return rutasDe(Servicios.IDENTIDAD, IDENTIDAD);
    }

    @Bean
    @Order(2)
    public RouterFunction<ServerResponse> rutasDeInventario() {
        return rutasDe(Servicios.INVENTARIO, INVENTARIO);
    }

    @Bean
    @Order(3)
    public RouterFunction<ServerResponse> rutasDeVentas() {
        return rutasDe(Servicios.VENTAS, VENTAS);
    }

    private RouterFunction<ServerResponse> rutasDe(String servicio, List<String> recursos) {
        return route(servicio)
                .route(cualquieraDe(recursos), http())
                .before(uri(destinos.de(servicio)))
                .onError(this::esFallaDeConexion, (error, peticion) -> escritorDeErrorHttp.respuesta(503,
                        EscritorDeErrorHttp.TIPO_SISTEMA,
                        "El servicio de " + servicio + " no esta disponible; intenta de nuevo en unos momentos"))
                .build();
    }

    private static RequestPredicate cualquieraDe(List<String> recursos) {
        return recursos.stream()
                .map(recurso -> RequestPredicates.path(PREFIJO + recurso + "/**"))
                .reduce(RequestPredicate::or)
                .orElseThrow();
    }

    private boolean esFallaDeConexion(Throwable error) {
        Throwable actual = error;
        while (actual != null) {
            if (actual instanceof ResourceAccessException || actual instanceof IOException) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
