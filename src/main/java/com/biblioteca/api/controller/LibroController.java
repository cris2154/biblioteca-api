package com.biblioteca.api.controller;

import com.biblioteca.api.dto.GeneroOptionResponse;
import com.biblioteca.api.dto.LibroRequest;
import com.biblioteca.api.dto.LibroResponse;
import com.biblioteca.api.dto.ResumenBibliotecaResponse;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.model.LibroArchivo;
import com.biblioteca.api.model.TipoArchivoLibro;
import com.biblioteca.api.service.LibroArchivoService;
import com.biblioteca.api.service.LibroService;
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

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/libros")
public class LibroController {

    private final LibroService libroService;
    private final LibroArchivoService archivoService;

    public LibroController(LibroService libroService, LibroArchivoService archivoService) {
        this.libroService = libroService;
        this.archivoService = archivoService;
    }

    @GetMapping
    public List<LibroResponse> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) GeneroLibro genero,
            @RequestParam(required = false) Long autorId,
            @RequestParam(required = false) Boolean soloDisponibles
    ) {
        return libroService.listar(q, genero, autorId, soloDisponibles);
    }

    @GetMapping("/{id}")
    public LibroResponse obtener(@PathVariable Long id) {
        return libroService.obtenerPorId(id);
    }

    @GetMapping("/resumen")
    public ResumenBibliotecaResponse resumen() {
        return libroService.obtenerResumen();
    }

    @GetMapping("/generos")
    public List<GeneroOptionResponse> generos() {
        return Arrays.stream(GeneroLibro.values())
                .map(g -> new GeneroOptionResponse(g.name(), g.getEtiqueta()))
                .toList();
    }

    @PostMapping
    public ResponseEntity<LibroResponse> crear(@Valid @RequestBody LibroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(libroService.crear(request));
    }

    @PutMapping("/{id}")
    public LibroResponse actualizar(@PathVariable Long id, @Valid @RequestBody LibroRequest request) {
        return libroService.actualizar(id, request);
    }

    @PatchMapping("/{id}/prestar")
    public LibroResponse prestar(@PathVariable Long id) {
        return libroService.prestarEjemplar(id);
    }

    @PatchMapping("/{id}/devolver")
    public LibroResponse devolver(@PathVariable Long id) {
        return libroService.devolverEjemplar(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        libroService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    // ---------- Portada (imagen optimizada en WebP) ----------

    @PostMapping(value = "/{id}/portada", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LibroResponse subirPortada(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        archivoService.guardarPortada(id, file);
        return libroService.obtenerPorId(id);
    }

    @GetMapping("/{id}/portada")
    public ResponseEntity<byte[]> obtenerPortada(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        LibroArchivo archivo = archivoService.obtener(id, TipoArchivoLibro.PORTADA);
        return construirRespuestaArchivo(archivo, download);
    }

    @DeleteMapping("/{id}/portada")
    public ResponseEntity<Void> eliminarPortada(@PathVariable Long id) {
        archivoService.eliminar(id, TipoArchivoLibro.PORTADA);
        return ResponseEntity.noContent().build();
    }

    // ---------- Archivo de lectura / descarga (PDF, TXT, MD, imagen) ----------

    @PostMapping(value = "/{id}/archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LibroResponse subirArchivo(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        archivoService.guardarLectura(id, file);
        return libroService.obtenerPorId(id);
    }

    @GetMapping("/{id}/archivo")
    public ResponseEntity<byte[]> obtenerArchivo(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        LibroArchivo archivo = archivoService.obtener(id, TipoArchivoLibro.LECTURA);
        return construirRespuestaArchivo(archivo, download);
    }

    @DeleteMapping("/{id}/archivo")
    public ResponseEntity<Void> eliminarArchivo(@PathVariable Long id) {
        archivoService.eliminar(id, TipoArchivoLibro.LECTURA);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<byte[]> construirRespuestaArchivo(LibroArchivo archivo, boolean download) {
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(archivo.getNombreOriginal(), StandardCharsets.UTF_8)
                .build();

        CacheControl cache = (!download && archivo.getTipo() == TipoArchivoLibro.PORTADA)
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
