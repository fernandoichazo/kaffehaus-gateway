package com.maestria.kaffehaus.gateway.Presentation.Salud;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.maestria.kaffehaus.gateway.Application.Salud.ConsultarSaludAgregadaUseCase;
import com.maestria.kaffehaus.gateway.Application.Salud.SaludAgregadaResponse;

@RestController
@RequestMapping("api/v1/salud")
public class SaludControllerV1 {

    private final ConsultarSaludAgregadaUseCase consultarSaludAgregadaUseCase;

    public SaludControllerV1(ConsultarSaludAgregadaUseCase consultarSaludAgregadaUseCase) {
        this.consultarSaludAgregadaUseCase = consultarSaludAgregadaUseCase;
    }

    @GetMapping
    public ResponseEntity<SaludAgregadaResponse> consultar() {
        SaludAgregadaResponse salud = consultarSaludAgregadaUseCase.execute();
        return ResponseEntity.status(salud.estaCaido() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK).body(salud);
    }
}
