package com.maestria.kaffehaus.gateway;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public final class ServicioFalso {

    public record Respuesta(int codigo, String cuerpo, long demoraMs) {}

    public record Recibida(String metodo, String ruta, String autorizacion, String cuerpo) {}

    private final HttpServer servidor;
    private final Map<String, Respuesta> respuestas = new ConcurrentHashMap<>();
    private final List<Recibida> recibidas = new CopyOnWriteArrayList<>();

    public ServicioFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", this::atender);
        servidor.start();
    }

    public String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    public void responder(String metodoYRuta, int codigo, String cuerpo) {
        respuestas.put(metodoYRuta, new Respuesta(codigo, cuerpo, 0));
    }

    public void responderTarde(String metodoYRuta, long demoraMs) {
        respuestas.put(metodoYRuta, new Respuesta(200, "{}", demoraMs));
    }

    public List<Recibida> recibidas() {
        return recibidas;
    }

    public void reiniciar() {
        respuestas.clear();
        recibidas.clear();
    }

    public void detener() {
        servidor.stop(0);
    }

    private void atender(HttpExchange intercambio) throws IOException {
        String ruta = intercambio.getRequestURI().toString();
        String cuerpoRecibido = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        recibidas.add(new Recibida(intercambio.getRequestMethod(), ruta,
                intercambio.getRequestHeaders().getFirst("Authorization"), cuerpoRecibido));
        Respuesta respuesta = respuestas.getOrDefault(intercambio.getRequestMethod() + " " + intercambio.getRequestURI().getPath(),
                new Respuesta(200, "{\"ruta\":\"" + ruta + "\"}", 0));
        if (respuesta.demoraMs() > 0) {
            try {
                Thread.sleep(respuesta.demoraMs());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        byte[] bytes = respuesta.cuerpo().getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "application/json");
        intercambio.sendResponseHeaders(respuesta.codigo(), bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(bytes);
            }
        }
        intercambio.close();
    }
}
