package com.edificios.api.controller;

import com.edificios.api.dto.SimulacionResponse;
import com.edificios.api.service.SimulacionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulacion")
public class SimulacionController {

    private final SimulacionService simulacionService;

    public SimulacionController(SimulacionService simulacionService) {
        this.simulacionService = simulacionService;
    }

    @PostMapping("/generar")
    @ResponseStatus(HttpStatus.CREATED)
    public SimulacionResponse generar() {
        return simulacionService.generarLoteSimulado();
    }
}
