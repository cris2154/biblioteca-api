package com.edificios.api.repository;

import com.edificios.api.model.Departamento;
import com.edificios.api.model.EstadoDepartamento;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long>, JpaSpecificationExecutor<Departamento> {

    @EntityGraph(attributePaths = "edificio")
    Optional<Departamento> findWithEdificioByIdDepartamento(Long idDepartamento);

    @Override
    @EntityGraph(attributePaths = "edificio")
    List<Departamento> findAll(Specification<Departamento> spec, Sort sort);

    long countByEdificioIdEdificio(Long idEdificio);

    long countByEdificioIdEdificioAndEstado(Long idEdificio, EstadoDepartamento estado);

    long countByEstado(EstadoDepartamento estado);

    @Query("SELECT COALESCE(AVG(d.precioAlquiler), 0) FROM Departamento d WHERE d.estado = :estado")
    BigDecimal promedioPrecioPorEstado(@Param("estado") EstadoDepartamento estado);
}
