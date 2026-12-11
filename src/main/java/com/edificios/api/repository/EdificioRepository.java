package com.edificios.api.repository;

import com.edificios.api.model.Edificio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EdificioRepository extends JpaRepository<Edificio, Long> {

    List<Edificio> findAllByOrderByDireccionAsc();

    List<Edificio> findByDireccionContainingIgnoreCaseOrEncargadoContainingIgnoreCaseOrderByDireccionAsc(
            String direccion,
            String encargado
    );

    boolean existsByDireccionIgnoreCase(String direccion);

    boolean existsByDireccionIgnoreCaseAndIdEdificioNot(String direccion, Long idEdificio);
}
