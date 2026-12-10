package com.maestria.kaffehaus.gateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public final class ClienteDePrueba {

    private final HttpClient cliente = HttpClient.newHttpClient();
    private final String base;

    public ClienteDePrueba(int puerto) {
        this.base = "http://127.0.0.1:" + puerto;
    }

    public HttpResponse<String> enviar(String metodo, String ruta, String cuerpo, Map<String, String> cabeceras) {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base + ruta))
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(cuerpo));
        if (cuerpo != null) {
            peticion.header("Content-Type", "application/json");
        }
        cabeceras.forEach(peticion::header);
        try {
            return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    public HttpResponse<String> get(String ruta, String token) {
        return enviar("GET", ruta, null, token == null ? Map.of() : Map.of("Authorization", "Bearer " + token));
    }
}
