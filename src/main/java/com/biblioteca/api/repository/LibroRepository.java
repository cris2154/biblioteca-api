package com.biblioteca.api.repository;

import com.biblioteca.api.model.Libro;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LibroRepository extends JpaRepository<Libro, Long>, JpaSpecificationExecutor<Libro> {

    @EntityGraph(attributePaths = "autor")
    Optional<Libro> findWithAutorById(Long id);

    @Override
    @EntityGraph(attributePaths = "autor")
    List<Libro> findAll(Specification<Libro> spec, Sort sort);

    boolean existsByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCaseAndIdNot(String isbn, Long id);

    long countByAutorId(Long autorId);

    long countByDisponibleTrue();

    @Query("SELECT COALESCE(SUM(l.stock), 0) FROM Libro l")
    long sumarStockTotal();
}
