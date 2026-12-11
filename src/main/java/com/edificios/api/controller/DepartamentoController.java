package com.edificios.api.controller;

import com.edificios.api.dto.DepartamentoRequest;
import com.edificios.api.dto.DepartamentoResponse;
import com.edificios.api.dto.EstadoOptionResponse;
import com.edificios.api.dto.ResumenInmueblesResponse;
import com.edificios.api.model.DepartamentoArchivo;
import com.edificios.api.model.EstadoDepartamento;
import com.edificios.api.model.TipoArchivoDepartamento;
import com.edificios.api.service.ActividadLogService;
import com.edificios.api.service.DepartamentoService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/departamentos")
public class DepartamentoController {

    private final DepartamentoService departamentoService;
    private final InmuebleArchivoService archivoService;
    private final ActividadLogService logService;

    public DepartamentoController(
            DepartamentoService departamentoService,
            InmuebleArchivoService archivoService,
            ActividadLogService logService
    ) {
        this.departamentoService = departamentoService;
        this.archivoService = archivoService;
        this.logService = logService;
    }

    @GetMapping
    public List<DepartamentoResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long idEdificio,
            @RequestParam(required = false) EstadoDepartamento estado,
            @RequestParam(required = false) Integer minHabitaciones,
            @RequestParam(required = false) Integer minBanos,
            @RequestParam(required = false) BigDecimal precioMax
    ) {
        return departamentoService.listar(q, idEdificio, estado, minHabitaciones, minBanos, precioMax);
    }

    @GetMapping("/{id}")
    public DepartamentoResponse obtener(@PathVariable Long id) {
        return departamentoService.obtenerPorId(id);
    }

    @GetMapping("/resumen")
    public ResumenInmueblesResponse resumen() {
        return departamentoService.obtenerResumen();
    }

    @GetMapping("/estados")
    public List<EstadoOptionResponse> estados() {
        return Arrays.stream(EstadoDepartamento.values())
                .map(e -> new EstadoOptionResponse(e.name(), e.getEtiqueta()))
                .toList();
    }

    @PostMapping
    public ResponseEntity<DepartamentoResponse> crear(@Valid @RequestBody DepartamentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departamentoService.crear(request));
    }

    @PutMapping("/{id}")
    public DepartamentoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody DepartamentoRequest request
    ) {
        return departamentoService.actualizar(id, request);
    }

    @PatchMapping("/{id}/alquilar")
    public DepartamentoResponse alquilar(@PathVariable Long id) {
        return departamentoService.alquilar(id);
    }

    @PatchMapping("/{id}/liberar")
    public DepartamentoResponse liberar(@PathVariable Long id) {
        return departamentoService.liberar(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        departamentoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DepartamentoResponse subirFoto(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        archivoService.guardarArchivoDepartamento(id, TipoArchivoDepartamento.FOTO, file);
        return departamentoService.obtenerPorId(id);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> obtenerFoto(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        return respuesta(archivoService.obtenerArchivoDepartamento(id, TipoArchivoDepartamento.FOTO), download);
    }

    @DeleteMapping("/{id}/foto")
    public ResponseEntity<Void> eliminarFoto(@PathVariable Long id) {
        archivoService.eliminarArchivoDepartamento(id, TipoArchivoDepartamento.FOTO);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/documento", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DepartamentoResponse subirDocumento(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        archivoService.guardarArchivoDepartamento(id, TipoArchivoDepartamento.DOCUMENTO, file);
        return departamentoService.obtenerPorId(id);
    }

    @GetMapping("/{id}/documento")
    public ResponseEntity<byte[]> obtenerDocumento(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        DepartamentoArchivo doc = archivoService.obtenerArchivoDepartamento(id, TipoArchivoDepartamento.DOCUMENTO);
        if (download) {
            logService.registrar("ARCHIVO", "DOCUMENTO_DESCARGADO", id, doc.getNombreOriginal(),
                    doc.getTamanoBytes() + " bytes descargados.");
        }
        return respuesta(doc, download);
    }

    @DeleteMapping("/{id}/documento")
    public ResponseEntity<Void> eliminarDocumento(@PathVariable Long id) {
        archivoService.eliminarArchivoDepartamento(id, TipoArchivoDepartamento.DOCUMENTO);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<byte[]> respuesta(DepartamentoArchivo archivo, boolean download) {
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(archivo.getNombreOriginal(), StandardCharsets.UTF_8)
                .build();
        CacheControl cache = (!download && archivo.getTipo() == TipoArchivoDepartamento.FOTO)
                ? CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic()
                : CacheControl.noCache();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.getContentType()))
                .contentLength(archivo.getTamanoBytes())
                .cacheControl(cache)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(archivo.getDatos());
    }
}
