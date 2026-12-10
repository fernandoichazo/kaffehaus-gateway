package com.maestria.kaffehaus.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.time.Instant;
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
class GatewayIntegracionTest {

    private static final ServicioFalso IDENTIDAD_Y_VENTAS = iniciar();
    private static final ServicioFalso INVENTARIO = iniciar();
    private static final ServicioFalso KEYCLOAK = iniciar();

    @LocalServerPort private int puerto;

    private ClienteDePrueba cliente;

    private static ServicioFalso iniciar() {
        try {
            return new ServicioFalso();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("SERVER_PORT", () -> "0");
        registro.add("IDENTIDAD_URL", IDENTIDAD_Y_VENTAS::url);
        registro.add("VENTAS_URL", IDENTIDAD_Y_VENTAS::url);
        registro.add("INVENTARIO_URL", INVENTARIO::url);
        registro.add("KEYCLOAK_ISSUER", () -> Tokens.EMISOR);
        registro.add("KEYCLOAK_JWKS_URL", () -> KEYCLOAK.url() + Tokens.RUTA_DE_CLAVES);
        registro.add("KEYCLOAK_AUDIENCIA", () -> Tokens.AUDIENCIA);
        registro.add("KEYCLOAK_SALUD_URL", () -> KEYCLOAK.url() + Tokens.RUTA_DE_SALUD);
        registro.add("CORS_ORIGENES", () -> "http://localhost:[*]");
        registro.add("spring.http.clients.read-timeout", () -> "1s");
    }

    @AfterAll
    static void detener() {
        IDENTIDAD_Y_VENTAS.detener();
        INVENTARIO.detener();
        KEYCLOAK.detener();
    }

    @BeforeEach
    void preparar() {
        IDENTIDAD_Y_VENTAS.reiniciar();
        INVENTARIO.reiniciar();
        KEYCLOAK.reiniciar();
        KEYCLOAK.responder("GET " + Tokens.RUTA_DE_CLAVES, 200, Tokens.JWKS);
        KEYCLOAK.responder("GET " + Tokens.RUTA_DE_SALUD, 200, "{\"status\":\"UP\",\"checks\":[]}");
        cliente = new ClienteDePrueba(puerto);
    }

    private static Map<?, ?> json(HttpResponse<String> respuesta) {
        return JsonMapper.shared().readValue(respuesta.body(), Map.class);
    }

    @Test
    void cadaPrefijoVaASuServicioSinReescribirLaRutaYConElTokenIntacto() {
        String token = Tokens.acceso();

        HttpResponse<String> producto = cliente.get("/api/v1/producto?skip=0&limit=5", token);
        HttpResponse<String> venta = cliente.get("/api/v1/venta/abc", token);
        HttpResponse<String> usuario = cliente.get("/api/v1/usuario", token);

        assertEquals(200, producto.statusCode());
        assertEquals(1, INVENTARIO.recibidas().size());
        assertEquals("/api/v1/producto?skip=0&limit=5", INVENTARIO.recibidas().get(0).ruta());
        assertEquals("Bearer " + token, INVENTARIO.recibidas().get(0).autorizacion());
        assertEquals(200, venta.statusCode());
        assertEquals(200, usuario.statusCode());
        assertEquals("/api/v1/venta/abc", IDENTIDAD_Y_VENTAS.recibidas().get(0).ruta());
        assertEquals("/api/v1/usuario", IDENTIDAD_Y_VENTAS.recibidas().get(1).ruta());
    }

    @Test
    void lasRutasReubicadasVanAlServicioNuevo() {
        String token = Tokens.acceso();

        cliente.get("/api/v1/proveedor", token);
        cliente.get("/api/v1/entidad", token);
        cliente.get("/api/v1/pedido", token);
        cliente.get("/api/v1/cliente", token);

        assertEquals(2, INVENTARIO.recibidas().size());
        assertEquals(2, IDENTIDAD_Y_VENTAS.recibidas().size());
    }

    @Test
    void laConsultaDeOperacionDeCadaServicioVaASuServicio() {
        String token = Tokens.acceso();

        cliente.get("/api/v1/operacion-inventario/dlt", token);
        cliente.get("/api/v1/operacion-ventas/outbox-pendiente", token);
        cliente.get("/api/v1/operacion-identidad/dlt", token);

        assertEquals(1, INVENTARIO.recibidas().size());
        assertEquals("/api/v1/operacion-inventario/dlt", INVENTARIO.recibidas().get(0).ruta());
        assertEquals(List.of("/api/v1/operacion-ventas/outbox-pendiente", "/api/v1/operacion-identidad/dlt"),
                IDENTIDAD_Y_VENTAS.recibidas().stream().map(recibida -> recibida.ruta()).toList());
    }

    @Test
    void elCuerpoYElMetodoLleganAlServicio() {
        HttpResponse<String> respuesta = cliente.enviar("PUT", "/api/v1/venta/1", "{\"motivo\":\"x\"}",
                Map.of("Authorization", "Bearer " + Tokens.acceso()));

        assertEquals(200, respuesta.statusCode());
        assertEquals("PUT", IDENTIDAD_Y_VENTAS.recibidas().get(0).metodo());
        assertEquals("{\"motivo\":\"x\"}", IDENTIDAD_Y_VENTAS.recibidas().get(0).cuerpo());
    }

    @Test
    void losErroresDelServicioSeReenvianTalCual() {
        String error = "{\"codigo\":409,\"tipo\":\"Domain Exception\",\"error\":\"STOCK_INSUFICIENTE\",\"mensaje\":\"Stock insuficiente\",\"detalle\":{\"faltantes\":[]}}";
        IDENTIDAD_Y_VENTAS.responder("POST /api/v1/venta", 409, error);

        HttpResponse<String> respuesta = cliente.enviar("POST", "/api/v1/venta", "{}", Map.of("Authorization", "Bearer " + Tokens.acceso()));

        assertEquals(409, respuesta.statusCode());
        assertEquals(error, respuesta.body());
    }

    @Test
    void sinTokenResponde401SinLlegarAlServicio() {
        HttpResponse<String> respuesta = cliente.get("/api/v1/producto", null);

        assertEquals(401, respuesta.statusCode());
        assertEquals("Authorization Exception", json(respuesta).get("tipo"));
        assertEquals("Falta la cabecera Authorization con un token Bearer valido", json(respuesta).get("mensaje"));
        assertTrue(INVENTARIO.recibidas().isEmpty());
    }

    @Test
    void unTokenInvalidoResponde401() {
        assertEquals(401, cliente.get("/api/v1/producto", "no-es-un-jwt").statusCode());
        assertEquals(401, cliente.get("/api/v1/producto", Tokens.hmac()).statusCode());
        assertEquals(401, cliente.get("/api/v1/producto", Tokens.firmado(Tokens.OTRAS_CLAVES, Tokens.EMISOR, Tokens.AUDIENCIA,
                Instant.now().plusSeconds(300))).statusCode());
        assertEquals(401, cliente.get("/api/v1/producto", Tokens.firmado(Tokens.CLAVES, "http://otro/realms/kaffehaus",
                Tokens.AUDIENCIA, Instant.now().plusSeconds(300))).statusCode());
        assertEquals(401, cliente.get("/api/v1/producto", Tokens.firmado(Tokens.CLAVES, Tokens.EMISOR, Tokens.AUDIENCIA,
                Instant.now().minusSeconds(120))).statusCode());
        HttpResponse<String> otraAudiencia = cliente.get("/api/v1/producto", Tokens.firmado(Tokens.CLAVES, Tokens.EMISOR,
                "account", Instant.now().plusSeconds(300)));
        assertEquals(401, otraAudiencia.statusCode());
        assertEquals("El token no es valido o ha expirado", json(otraAudiencia).get("mensaje"));
        assertTrue(INVENTARIO.recibidas().isEmpty());
    }

    @Test
    void elLoginPropioYaNoExisteNiEsPublico() {
        HttpResponse<String> sinToken = cliente.enviar("POST", "/api/v1/auth/login", "{\"email\":\"a\"}", Map.of());
        HttpResponse<String> conToken = cliente.enviar("POST", "/api/v1/auth/login", "{\"email\":\"a\"}",
                Map.of("Authorization", "Bearer " + Tokens.acceso()));

        assertEquals(401, sinToken.statusCode());
        assertEquals(404, conToken.statusCode());
        assertTrue(IDENTIDAD_Y_VENTAS.recibidas().isEmpty());
    }

    @Test
    void lasClavesSeDescarganDeKeycloakYSeReutilizan() {
        cliente.get("/api/v1/producto", Tokens.acceso());
        cliente.get("/api/v1/producto", Tokens.acceso());

        assertTrue(KEYCLOAK.recibidas().stream().filter(r -> r.ruta().equals(Tokens.RUTA_DE_CLAVES)).count() <= 1);
    }

    @Test
    void lasRutasInternasNoExistenHaciaAfuera() {
        HttpResponse<String> respuesta = cliente.get("/api/v1/interno/replicas", Tokens.acceso());

        assertEquals(404, respuesta.statusCode());
        assertEquals(404, ((Number) json(respuesta).get("codigo")).intValue());
        assertTrue(IDENTIDAD_Y_VENTAS.recibidas().isEmpty());
        assertTrue(INVENTARIO.recibidas().isEmpty());
    }

    @Test
    void unServicioQueNoRespondeATiempoDa503() {
        INVENTARIO.responderTarde("GET /api/v1/producto", 2500);

        HttpResponse<String> respuesta = cliente.get("/api/v1/producto", Tokens.acceso());

        assertEquals(503, respuesta.statusCode());
        assertEquals("System Exception", json(respuesta).get("tipo"));
    }

    @Test
    void elPreflightDeUnOrigenPermitidoSeResuelveEnElGateway() {
        HttpResponse<String> respuesta = cliente.enviar("OPTIONS", "/api/v1/venta", null, Map.of(
                "Origin", "http://localhost:5173",
                "Access-Control-Request-Method", "POST",
                "Access-Control-Request-Headers", "authorization,content-type"));

        assertEquals(200, respuesta.statusCode());
        assertEquals("http://localhost:5173", respuesta.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
        assertTrue(IDENTIDAD_Y_VENTAS.recibidas().isEmpty());
    }

    @Test
    void unOrigenNoPermitidoSeRechaza() {
        HttpResponse<String> respuesta = cliente.enviar("OPTIONS", "/api/v1/venta", null, Map.of(
                "Origin", "https://ajeno.com",
                "Access-Control-Request-Method", "POST"));

        assertEquals(403, respuesta.statusCode());
    }

    @Test
    void laSaludAgregaLaDeCadaServicio() {
        IDENTIDAD_Y_VENTAS.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\",\"baseDeDatos\":\"UP\"}");
        INVENTARIO.responder("GET /api/v1/salud", 503, "{\"estado\":\"DOWN\",\"baseDeDatos\":\"DOWN\"}");

        HttpResponse<String> respuesta = cliente.get("/api/v1/salud", null);

        assertEquals(200, respuesta.statusCode());
        Map<?, ?> salud = json(respuesta);
        assertEquals("DEGRADADO", salud.get("estado"));
        assertEquals(Map.of("identidad", "UP", "inventario", "DOWN", "ventas", "UP", "keycloak", "UP"), salud.get("servicios"));
    }

    @Test
    void conKeycloakCaidoLaSaludQuedaDegradada() {
        IDENTIDAD_Y_VENTAS.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\"}");
        INVENTARIO.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\"}");
        KEYCLOAK.responder("GET " + Tokens.RUTA_DE_SALUD, 503, "{\"status\":\"DOWN\"}");

        HttpResponse<String> respuesta = cliente.get("/api/v1/salud", null);

        assertEquals(200, respuesta.statusCode());
        Map<?, ?> salud = json(respuesta);
        assertEquals("DEGRADADO", salud.get("estado"));
        assertEquals("DOWN", ((Map<?, ?>) salud.get("servicios")).get("keycloak"));
    }

    @Test
    void conTodoArribaLaSaludEsUp() {
        IDENTIDAD_Y_VENTAS.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\"}");
        INVENTARIO.responder("GET /api/v1/salud", 200, "{\"estado\":\"UP\"}");

        HttpResponse<String> respuesta = cliente.get("/api/v1/salud", null);

        assertEquals(200, respuesta.statusCode());
        assertEquals("UP", json(respuesta).get("estado"));
    }

    @Test
    void laSiembraSeRepartePorDestinoYUneLasRespuestas() {
        IDENTIDAD_Y_VENTAS.responder("POST /api/v1/seed", 200, "{\"creados\":[\"rol Administrador\",\"cliente Mostrador\"],\"existentes\":[]}");
        INVENTARIO.responder("POST /api/v1/seed", 200, "{\"creados\":[\"unidad Unidad\"],\"existentes\":[\"tipo Insumo\"]}");

        HttpResponse<String> respuesta = cliente.enviar("POST", "/api/v1/seed", null, Map.of("Authorization", "Bearer abc"));

        assertEquals(200, respuesta.statusCode());
        Map<?, ?> siembra = json(respuesta);
        assertEquals(java.util.List.of("rol Administrador", "cliente Mostrador", "unidad Unidad"), siembra.get("creados"));
        assertEquals(java.util.List.of("tipo Insumo"), siembra.get("existentes"));
        assertEquals(1, IDENTIDAD_Y_VENTAS.recibidas().size());
        assertEquals("Bearer abc", IDENTIDAD_Y_VENTAS.recibidas().get(0).autorizacion());
        assertEquals(1, INVENTARIO.recibidas().size());
    }

    @Test
    void unRechazoDeLaSiembraSeReenviaTalCual() {
        String error = "{\"codigo\":409,\"tipo\":\"Domain Exception\",\"mensaje\":\"Falta SEED_ADMIN_CONTRASENA\"}";
        IDENTIDAD_Y_VENTAS.responder("POST /api/v1/seed", 409, error);

        HttpResponse<String> respuesta = cliente.enviar("POST", "/api/v1/seed", null, Map.of());

        assertEquals(409, respuesta.statusCode());
        assertEquals(error, respuesta.body());
    }
}
