package com.maestria.kaffehaus.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayConServicioCaidoIntegracionTest {

    private static final ServicioFalso IDENTIDAD_Y_VENTAS;
    private static final ServicioFalso KEYCLOAK;
    private static final String CAIDO = "http://127.0.0.1:" + puertoLibre();

    static {
        try {
            IDENTIDAD_Y_VENTAS = new ServicioFalso();
            KEYCLOAK = new ServicioFalso();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @LocalServerPort private int puerto;

    private ClienteDePrueba cliente;

    private static int puertoLibre() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("SERVER_PORT", () -> "0");
        registro.add("IDENTIDAD_URL", IDENTIDAD_Y_VENTAS::url);
        registro.add("VENTAS_URL", IDENTIDAD_Y_VENTAS::url);
        registro.add("INVENTARIO_URL", () -> CAIDO);
        registro.add("KEYCLOAK_ISSUER", () -> Tokens.EMISOR);
        registro.add("KEYCLOAK_JWKS_URL", () -> KEYCLOAK.url() + Tokens.RUTA_DE_CLAVES);
        registro.add("KEYCLOAK_AUDIENCIA", () -> Tokens.AUDIENCIA);
        registro.add("KEYCLOAK_SALUD_URL", () -> KEYCLOAK.url() + Tokens.RUTA_DE_SALUD);
        registro.add("CORS_ORIGENES", () -> "http://localhost:[*]");
    }

    @AfterAll
    static void detener() {
        IDENTIDAD_Y_VENTAS.detener();
        KEYCLOAK.detener();
    }

    @BeforeEach
    void preparar() {
        IDENTIDAD_Y_VENTAS.reiniciar();
        KEYCLOAK.reiniciar();
        KEYCLOAK.responder("GET " + Tokens.RUTA_DE_CLAVES, 200, Tokens.JWKS);
        KEYCLOAK.responder("GET " + Tokens.RUTA_DE_SALUD, 200, "{\"status\":\"UP\"}");
        cliente = new ClienteDePrueba(puerto);
    }

    private static Map<?, ?> json(HttpResponse<String> respuesta) {
        return JsonMapper.shared().readValue(respuesta.body(), Map.class);
    }

    @Test
    void soloFallanLasRutasDelServicioCaido() {
        HttpResponse<String> inventario = cliente.get("/api/v1/producto", Tokens.acceso());
        HttpResponse<String> ventas = cliente.get("/api/v1/venta", Tokens.acceso());

        assertEquals(503, inventario.statusCode());
        assertEquals("System Exception", json(inventario).get("tipo"));
        assertTrue(json(inventario).get("mensaje").toString().contains("inventario"));
        assertEquals(200, ventas.statusCode());
    }

    @Test
    void laSaludQuedaDegradada() {
        IDENTIDAD_Y_VENTAS.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\"}");

        HttpResponse<String> respuesta = cliente.get("/api/v1/salud", null);

        assertEquals(200, respuesta.statusCode());
        assertEquals("DEGRADADO", json(respuesta).get("estado"));
        assertEquals("DOWN", ((Map<?, ?>) json(respuesta).get("servicios")).get("inventario"));
    }

    @Test
    void conTodoCaidoLaSaludEs503() {
        IDENTIDAD_Y_VENTAS.responder("GET /api/v1/salud", 503, "{\"estado\":\"DOWN\"}");

        HttpResponse<String> respuesta = cliente.get("/api/v1/salud", null);

        assertEquals(503, respuesta.statusCode());
        assertEquals("DOWN", json(respuesta).get("estado"));
    }

    @Test
    void laSiembraIndicaQueServicioFalloYConservaLoSembrado() {
        IDENTIDAD_Y_VENTAS.responder("POST /api/v1/seed", 200, "{\"creados\":[\"rol Operador\"],\"existentes\":[]}");

        HttpResponse<String> respuesta = cliente.enviar("POST", "/api/v1/seed", null, Map.of());

        assertEquals(503, respuesta.statusCode());
        Map<?, ?> cuerpo = json(respuesta);
        assertTrue(cuerpo.get("mensaje").toString().contains("inventario"));
        Map<?, ?> detalle = (Map<?, ?>) cuerpo.get("detalle");
        assertEquals(List.of("inventario"), detalle.get("fallidos"));
        assertEquals(List.of("rol Operador"), detalle.get("creados"));
    }
}
