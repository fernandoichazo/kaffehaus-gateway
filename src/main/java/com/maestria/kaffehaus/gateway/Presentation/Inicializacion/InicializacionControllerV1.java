package com.maestria.kaffehaus.gateway.Presentation.Inicializacion;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.maestria.kaffehaus.gateway.Application.Inicializacion.RepartirSiembraUseCase;
import com.maestria.kaffehaus.gateway.Application.Inicializacion.ResultadoDeSiembra;
import com.maestria.kaffehaus.gateway.Application.Inicializacion.SembrarSistemaResponse;
import com.maestria.kaffehaus.gateway.Presentation.Seguridad.EscritorDeErrorHttp;

@RestController
@RequestMapping("api/v1/seed")
public class InicializacionControllerV1 {

    private final RepartirSiembraUseCase repartirSiembraUseCase;

    public InicializacionControllerV1(RepartirSiembraUseCase repartirSiembraUseCase) {
        this.repartirSiembraUseCase = repartirSiembraUseCase;
    }

    @PostMapping
    public ResponseEntity<?> sembrar(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        SembrarSistemaResponse siembra = repartirSiembraUseCase.execute(autorizacion);
        if (siembra.fueRechazada()) {
            ResultadoDeSiembra rechazo = siembra.getRechazo();
            return ResponseEntity.status(rechazo.getCodigo()).contentType(MediaType.APPLICATION_JSON).body(rechazo.getCuerpoDeError());
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("creados", siembra.getCreados());
        cuerpo.put("existentes", siembra.getExistentes());
        if (siembra.estaCompleta()) {
            return ResponseEntity.ok(cuerpo);
        }
        cuerpo.put("fallidos", siembra.getFallidos());
        return ResponseEntity.status(503).body(EscritorDeErrorHttp.cuerpo(503, EscritorDeErrorHttp.TIPO_SISTEMA,
                "No se pudo sembrar en: " + String.join(", ", siembra.getFallidos()) + "; repite la siembra cuando esten disponibles",
                cuerpo));
    }
}
