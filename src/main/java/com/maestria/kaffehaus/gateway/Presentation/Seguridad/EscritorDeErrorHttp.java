package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerResponse;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class EscritorDeErrorHttp {

    public static final String TIPO_AUTORIZACION = "Authorization Exception";
    public static final String TIPO_SISTEMA = "System Exception";
    public static final String TIPO_DOMINIO = "Domain Exception";

    private final ObjectMapper objectMapper;

    public EscritorDeErrorHttp(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public static ErrorResponse cuerpo(int codigo, String tipo, String mensaje, Object detalle) {
        return new ErrorResponse(codigo, tipo, null, mensaje, detalle, OffsetDateTime.now());
    }

    public ServerResponse respuesta(int codigo, String tipo, String mensaje) {
        return ServerResponse.status(codigo)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo(codigo, tipo, mensaje, null));
    }

    public void escribir(HttpServletResponse response, int codigo, String tipo, String mensaje) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(codigo);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), cuerpo(codigo, tipo, mensaje, null));
    }
}
