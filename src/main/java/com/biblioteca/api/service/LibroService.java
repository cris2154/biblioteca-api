package com.biblioteca.api.service;

import com.biblioteca.api.dto.LibroRequest;
import com.biblioteca.api.dto.LibroResponse;
import com.biblioteca.api.dto.ResumenBibliotecaResponse;
import com.biblioteca.api.exception.BusinessConflictException;
import com.biblioteca.api.exception.ResourceNotFoundException;
import com.biblioteca.api.model.Autor;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.model.Libro;
import com.biblioteca.api.model.TipoArchivoLibro;
import com.biblioteca.api.repository.AutorRepository;
import com.biblioteca.api.repository.LibroArchivoRepository;
import com.biblioteca.api.repository.LibroArchivoRepository.ArchivoMetaView;
import com.biblioteca.api.repository.LibroRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class LibroService {

    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;
    private final LibroArchivoRepository archivoRepository;

    public LibroService(
            LibroRepository libroRepository,
            AutorRepository autorRepository,
            LibroArchivoRepository archivoRepository
    ) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
        this.archivoRepository = archivoRepository;
    }

    public List<LibroResponse> listar(String q, GeneroLibro genero, Long autorId, Boolean soloDisponibles) {
        Specification<Libro> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("titulo")), patron),
                        cb.like(cb.lower(root.get("isbn")), patron),
                        cb.like(cb.lower(root.get("autor").get("nombre")), patron)
                ));
            }
            if (genero != null) {
                predicates.add(cb.equal(root.get("genero"), genero));
            }
            if (autorId != null) {
                predicates.add(cb.equal(root.get("autor").get("id"), autorId));
            }
            if (Boolean.TRUE.equals(soloDisponibles)) {
                predicates.add(cb.isTrue(root.get("disponible")));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        List<Libro> libros = libroRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"));
        Map<Long, Map<TipoArchivoLibro, ArchivoMetaView>> metasPorLibro = cargarMetas(libros);
        return libros.stream()
                .map(libro -> toResponse(libro, metasPorLibro.get(libro.getId())))
                .toList();
    }

    public LibroResponse obtenerPorId(Long id) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));
        Map<Long, Map<TipoArchivoLibro, ArchivoMetaView>> metas = cargarMetas(List.of(libro));
        return toResponse(libro, metas.get(libro.getId()));
    }

    public ResumenBibliotecaResponse obtenerResumen() {
        return new ResumenBibliotecaResponse(
                libroRepository.count(),
                libroRepository.countByDisponibleTrue(),
                libroRepository.sumarStockTotal(),
                autorRepository.count(),
                archivoRepository.countByTipo(TipoArchivoLibro.LECTURA)
        );
    }

    @Transactional
    public LibroResponse crear(LibroRequest request) {
        String isbnLimpio = request.isbn().trim().toUpperCase();
        if (libroRepository.existsByIsbnIgnoreCase(isbnLimpio)) {
            throw new BusinessConflictException("Ya existe un libro registrado con el ISBN " + isbnLimpio);
        }

        Autor autor = autorRepository.findById(request.autorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el autor con ID " + request.autorId()
                ));

        Libro libro = new Libro(
                request.titulo().trim(),
                isbnLimpio,
                request.anioPublicacion(),
                request.genero(),
                request.stock(),
                autor,
                limpiarOpcional(request.sinopsis())
        );

        Libro guardado = libroRepository.save(libro);
        return toResponse(guardado, Map.of());
    }

    @Transactional
    public LibroResponse actualizar(Long id, LibroRequest request) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));

        String isbnLimpio = request.isbn().trim().toUpperCase();
        if (libroRepository.existsByIsbnIgnoreCaseAndIdNot(isbnLimpio, id)) {
            throw new BusinessConflictException("Ya existe otro libro registrado con el ISBN " + isbnLimpio);
        }

        Autor autor = autorRepository.findById(request.autorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el autor con ID " + request.autorId()
                ));

        libro.setTitulo(request.titulo().trim());
        libro.setIsbn(isbnLimpio);
        libro.setAnioPublicacion(request.anioPublicacion());
        libro.setGenero(request.genero());
        libro.setStock(request.stock());
        libro.setAutor(autor);
        libro.setSinopsis(limpiarOpcional(request.sinopsis()));

        Libro guardado = libroRepository.save(libro);
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(guardado.getId()));
    }

    @Transactional
    public LibroResponse prestarEjemplar(Long id) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));

        if (libro.getStock() <= 0) {
            throw new BusinessConflictException(
                    "No hay ejemplares disponibles para prestar del libro '" + libro.getTitulo() + "'."
            );
        }

        libro.setStock(libro.getStock() - 1);
        Libro guardado = libroRepository.save(libro);
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(guardado.getId()));
    }

    @Transactional
    public LibroResponse devolverEjemplar(Long id) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));

        libro.setStock(libro.getStock() + 1);
        Libro guardado = libroRepository.save(libro);
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(guardado.getId()));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!libroRepository.existsById(id)) {
            throw new ResourceNotFoundException("No se encontró el libro con ID " + id);
        }
        archivoRepository.deleteByLibroId(id);
        libroRepository.deleteById(id);
    }

    private Map<Long, Map<TipoArchivoLibro, ArchivoMetaView>> cargarMetas(List<Libro> libros) {
        if (libros.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = libros.stream().map(Libro::getId).toList();
        Map<Long, Map<TipoArchivoLibro, ArchivoMetaView>> mapa = new HashMap<>();
        for (ArchivoMetaView meta : archivoRepository.findMetasByLibroIdIn(ids)) {
            mapa.computeIfAbsent(meta.getLibroId(), k -> new EnumMap<>(TipoArchivoLibro.class))
                    .put(meta.getTipo(), meta);
        }
        return mapa;
    }

    private LibroResponse toResponse(Libro libro, Map<TipoArchivoLibro, ArchivoMetaView> metas) {
        ArchivoMetaView portada = metas == null ? null : metas.get(TipoArchivoLibro.PORTADA);
        ArchivoMetaView lectura = metas == null ? null : metas.get(TipoArchivoLibro.LECTURA);
        String portadaVersion = portada == null
                ? null
                : String.valueOf(portada.getActualizadoEn().toInstant(ZoneOffset.UTC).toEpochMilli());

        return new LibroResponse(
                libro.getId(),
                libro.getTitulo(),
                libro.getIsbn(),
                libro.getAnioPublicacion(),
                libro.getGenero(),
                libro.getGenero().getEtiqueta(),
                libro.getStock(),
                libro.getDisponible(),
                libro.getAutor().getId(),
                libro.getAutor().getNombre(),
                libro.getSinopsis(),
                portada != null,
                portadaVersion,
                lectura != null,
                lectura != null ? lectura.getNombreOriginal() : null,
                lectura != null ? lectura.getContentType() : null,
                lectura != null ? lectura.getTamanoBytes() : null,
                libro.getCreadoEn(),
                libro.getActualizadoEn()
        );
    }

    private String limpiarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
