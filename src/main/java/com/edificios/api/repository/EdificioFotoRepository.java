package com.edificios.api.repository;

import com.edificios.api.model.EdificioFoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EdificioFotoRepository extends JpaRepository<EdificioFoto, Long> {

    interface FotoMetaView {
        Long getIdEdificio();
        LocalDateTime getActualizadoEn();
    }

    @Query("""
            SELECT f.edificio.idEdificio AS idEdificio,
                   f.actualizadoEn AS actualizadoEn
            FROM EdificioFoto f
            WHERE f.edificio.idEdificio IN :ids
            """)
    List<FotoMetaView> findMetasByEdificioIds(@Param("ids") List<Long> ids);

    Optional<EdificioFoto> findByEdificioIdEdificio(Long idEdificio);

    void deleteByEdificioIdEdificio(Long idEdificio);
}
