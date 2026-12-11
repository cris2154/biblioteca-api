package com.biblioteca.api.controller;

import com.biblioteca.api.dto.GeneroOptionResponse;
import com.biblioteca.api.dto.LibroRequest;
import com.biblioteca.api.dto.LibroResponse;
import com.biblioteca.api.dto.ResumenBibliotecaResponse;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.service.LibroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/libros")
public class LibroController {

    private final LibroService libroService;

    public LibroController(LibroService libroService) {
        this.libroService = libroService;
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
}
