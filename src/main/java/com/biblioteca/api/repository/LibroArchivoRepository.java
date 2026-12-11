package com.biblioteca.api.repository;

import com.biblioteca.api.model.LibroArchivo;
import com.biblioteca.api.model.TipoArchivoLibro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LibroArchivoRepository extends JpaRepository<LibroArchivo, Long> {

    interface ArchivoMetaView {
        Long getLibroId();
        TipoArchivoLibro getTipo();
        String getNombreOriginal();
        String getContentType();
        long getTamanoBytes();
        LocalDateTime getActualizadoEn();
    }

    @Query("""
            SELECT a.libro.id AS libroId,
                   a.tipo AS tipo,
                   a.nombreOriginal AS nombreOriginal,
                   a.contentType AS contentType,
                   a.tamanoBytes AS tamanoBytes,
                   a.actualizadoEn AS actualizadoEn
            FROM LibroArchivo a
            WHERE a.libro.id IN :libroIds
            """)
    List<ArchivoMetaView> findMetasByLibroIdIn(@Param("libroIds") List<Long> libroIds);

    Optional<LibroArchivo> findByLibroIdAndTipo(Long libroId, TipoArchivoLibro tipo);

    void deleteByLibroIdAndTipo(Long libroId, TipoArchivoLibro tipo);

    void deleteByLibroId(Long libroId);

    long countByTipo(TipoArchivoLibro tipo);
}
