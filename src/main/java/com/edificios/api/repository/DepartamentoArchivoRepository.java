package com.edificios.api.repository;

import com.edificios.api.model.DepartamentoArchivo;
import com.edificios.api.model.TipoArchivoDepartamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DepartamentoArchivoRepository extends JpaRepository<DepartamentoArchivo, Long> {

    interface ArchivoMetaView {
        Long getIdDepartamento();
        TipoArchivoDepartamento getTipo();
        String getNombreOriginal();
        String getContentType();
        long getTamanoBytes();
        LocalDateTime getActualizadoEn();
    }

    @Query("""
            SELECT a.departamento.idDepartamento AS idDepartamento,
                   a.tipo AS tipo,
                   a.nombreOriginal AS nombreOriginal,
                   a.contentType AS contentType,
                   a.tamanoBytes AS tamanoBytes,
                   a.actualizadoEn AS actualizadoEn
            FROM DepartamentoArchivo a
            WHERE a.departamento.idDepartamento IN :ids
            """)
    List<ArchivoMetaView> findMetasByDepartamentoIds(@Param("ids") List<Long> ids);

    Optional<DepartamentoArchivo> findByDepartamentoIdDepartamentoAndTipo(
            Long idDepartamento,
            TipoArchivoDepartamento tipo
    );

    void deleteByDepartamentoIdDepartamentoAndTipo(Long idDepartamento, TipoArchivoDepartamento tipo);

    void deleteByDepartamentoIdDepartamento(Long idDepartamento);

    long countByTipo(TipoArchivoDepartamento tipo);
}
