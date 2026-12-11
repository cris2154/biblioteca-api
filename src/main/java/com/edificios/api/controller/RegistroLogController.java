package com.edificios.api.controller;

import com.edificios.api.dto.RegistroLogResponse;
import com.edificios.api.service.ActividadLogService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/logs")
public class RegistroLogController {

    private final ActividadLogService logService;

    public RegistroLogController(ActividadLogService logService) {
        this.logService = logService;
    }

    @GetMapping
    public List<RegistroLogResponse> listar(
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String q
    ) {
        return logService.listar(modulo, q);
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(
            @RequestParam(required = false) String modulo,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "true") boolean download
    ) {
        byte[] contenido = logService.exportarArchivoLog(modulo, q).getBytes(StandardCharsets.UTF_8);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename("bitacora-inmobiliaria.log", StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .contentLength(contenido.length)
                .cacheControl(CacheControl.noCache())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(contenido);
    }
}
