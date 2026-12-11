package com.biblioteca.api.service;

import com.biblioteca.api.dto.LibroRequest;
import com.biblioteca.api.dto.LibroResponse;
import com.biblioteca.api.dto.ResumenBibliotecaResponse;
import com.biblioteca.api.exception.BusinessConflictException;
import com.biblioteca.api.exception.ResourceNotFoundException;
import com.biblioteca.api.model.Autor;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.model.Libro;
import com.biblioteca.api.repository.AutorRepository;
import com.biblioteca.api.repository.LibroRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LibroService {

    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;

    public LibroService(LibroRepository libroRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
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

        return libroRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public LibroResponse obtenerPorId(Long id) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));
        return toResponse(libro);
    }

    public ResumenBibliotecaResponse obtenerResumen() {
        return new ResumenBibliotecaResponse(
                libroRepository.count(),
                libroRepository.countByDisponibleTrue(),
                libroRepository.sumarStockTotal(),
                autorRepository.count()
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
                autor
        );

        Libro guardado = libroRepository.save(libro);
        return toResponse(guardado);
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

        return toResponse(libroRepository.save(libro));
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
        return toResponse(libroRepository.save(libro));
    }

    @Transactional
    public LibroResponse devolverEjemplar(Long id) {
        Libro libro = libroRepository.findWithAutorById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + id));

        libro.setStock(libro.getStock() + 1);
        return toResponse(libroRepository.save(libro));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!libroRepository.existsById(id)) {
            throw new ResourceNotFoundException("No se encontró el libro con ID " + id);
        }
        libroRepository.deleteById(id);
    }

    private LibroResponse toResponse(Libro libro) {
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
                libro.getCreadoEn(),
                libro.getActualizadoEn()
        );
    }
}
