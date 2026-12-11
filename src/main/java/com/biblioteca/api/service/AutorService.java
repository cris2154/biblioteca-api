package com.biblioteca.api.service;

import com.biblioteca.api.dto.AutorRequest;
import com.biblioteca.api.dto.AutorResponse;
import com.biblioteca.api.exception.BusinessConflictException;
import com.biblioteca.api.exception.ResourceNotFoundException;
import com.biblioteca.api.model.Autor;
import com.biblioteca.api.repository.AutorRepository;
import com.biblioteca.api.repository.LibroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AutorService {

    private final AutorRepository autorRepository;
    private final LibroRepository libroRepository;

    public AutorService(AutorRepository autorRepository, LibroRepository libroRepository) {
        this.autorRepository = autorRepository;
        this.libroRepository = libroRepository;
    }

    public List<AutorResponse> listar(String busqueda) {
        List<Autor> autores = (busqueda == null || busqueda.isBlank())
                ? autorRepository.findAllByOrderByNombreAsc()
                : autorRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(busqueda.trim());

        return autores.stream()
                .map(this::toResponse)
                .toList();
    }

    public AutorResponse obtenerPorId(Long id) {
        Autor autor = buscarEntidad(id);
        return toResponse(autor);
    }

    @Transactional
    public AutorResponse crear(AutorRequest request) {
        String nombreLimpio = request.nombre().trim();
        if (autorRepository.existsByNombreIgnoreCase(nombreLimpio)) {
            throw new BusinessConflictException("Ya existe un autor registrado con el nombre: " + nombreLimpio);
        }

        Autor autor = new Autor(
                nombreLimpio,
                request.nacionalidad().trim(),
                request.anioNacimiento(),
                limpiarOpcional(request.biografia())
        );

        Autor guardado = autorRepository.save(autor);
        return toResponse(guardado);
    }

    @Transactional
    public AutorResponse actualizar(Long id, AutorRequest request) {
        Autor autor = buscarEntidad(id);
        String nombreLimpio = request.nombre().trim();

        if (autorRepository.existsByNombreIgnoreCaseAndIdNot(nombreLimpio, id)) {
            throw new BusinessConflictException("Ya existe otro autor registrado con el nombre: " + nombreLimpio);
        }

        autor.setNombre(nombreLimpio);
        autor.setNacionalidad(request.nacionalidad().trim());
        autor.setAnioNacimiento(request.anioNacimiento());
        autor.setBiografia(limpiarOpcional(request.biografia()));

        return toResponse(autorRepository.save(autor));
    }

    @Transactional
    public void eliminar(Long id) {
        Autor autor = buscarEntidad(id);
        long cantidadLibros = libroRepository.countByAutorId(id);
        if (cantidadLibros > 0) {
            throw new BusinessConflictException(
                    "No se puede eliminar al autor '" + autor.getNombre()
                            + "' porque tiene " + cantidadLibros + " libro(s) asociado(s)."
            );
        }
        autorRepository.delete(autor);
    }

    public Autor buscarEntidad(Long id) {
        return autorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el autor con ID " + id));
    }

    private AutorResponse toResponse(Autor autor) {
        long totalLibros = libroRepository.countByAutorId(autor.getId());
        return new AutorResponse(
                autor.getId(),
                autor.getNombre(),
                autor.getNacionalidad(),
                autor.getAnioNacimiento(),
                autor.getBiografia(),
                totalLibros,
                autor.getCreadoEn()
        );
    }

    private String limpiarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
