package com.edificios.api.controller;

import com.edificios.api.dto.EdificioRequest;
import com.edificios.api.dto.EdificioResponse;
import com.edificios.api.model.EdificioFoto;
import com.edificios.api.service.EdificioService;
import com.edificios.api.service.InmuebleArchivoService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/edificios")
public class EdificioController {

    private final EdificioService edificioService;
    private final InmuebleArchivoService archivoService;

    public EdificioController(EdificioService edificioService, InmuebleArchivoService archivoService) {
        this.edificioService = edificioService;
        this.archivoService = archivoService;
    }

    @GetMapping
    public List<EdificioResponse> listar(@RequestParam(required = false) String q) {
        return edificioService.listar(q);
    }

    @GetMapping("/{id}")
    public EdificioResponse obtener(@PathVariable Long id) {
        return edificioService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<EdificioResponse> crear(@Valid @RequestBody EdificioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(edificioService.crear(request));
    }

    @PutMapping("/{id}")
    public EdificioResponse actualizar(@PathVariable Long id, @Valid @RequestBody EdificioRequest request) {
        return edificioService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        edificioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EdificioResponse subirFoto(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        archivoService.guardarFotoEdificio(id, file);
        return edificioService.obtenerPorId(id);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> obtenerFoto(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        EdificioFoto foto = archivoService.obtenerFotoEdificio(id);
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(foto.getNombreOriginal(), StandardCharsets.UTF_8)
                .build();
        CacheControl cache = download
                ? CacheControl.noCache()
                : CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getContentType()))
                .contentLength(foto.getTamanoBytes())
                .cacheControl(cache)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(foto.getDatos());
    }

    @DeleteMapping("/{id}/foto")
    public ResponseEntity<Void> eliminarFoto(@PathVariable Long id) {
        archivoService.eliminarFotoEdificio(id);
        return ResponseEntity.noContent().build();
    }
}
