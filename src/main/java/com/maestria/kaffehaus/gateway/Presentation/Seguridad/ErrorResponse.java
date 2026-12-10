package com.maestria.kaffehaus.gateway.Presentation.Seguridad;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int codigo, String tipo, String error, String mensaje, Object detalle, OffsetDateTime timestamp) {}
