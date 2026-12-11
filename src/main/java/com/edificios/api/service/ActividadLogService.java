package com.edificios.api.service;

import com.edificios.api.dto.RegistroLogResponse;
import com.edificios.api.model.RegistroLog;
import com.edificios.api.repository.RegistroLogRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class ActividadLogService {

    private static final Logger log = LoggerFactory.getLogger(ActividadLogService.class);
    private static final DateTimeFormatter LOG_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RegistroLogRepository repository;

    public ActividadLogService(RegistroLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RegistroLogResponse registrar(
            String modulo,
            String accion,
            Long entidadId,
            String referencia,
            String detalle
    ) {
        String mod = normalizar(modulo, "SISTEMA", 30).toUpperCase(Locale.ROOT);
        String acc = normalizar(accion, "EVENTO", 40).toUpperCase(Locale.ROOT);
        String ref = normalizar(referencia, "-", 160);
        String det = normalizar(detalle, "-", 500);

        RegistroLog guardado = repository.save(new RegistroLog(mod, acc, entidadId, ref, det, "INFO"));
        log.info("[{}] {} | id={} | ref={} | {}", mod, acc, entidadId, ref, det);
        return toResponse(guardado);
    }

    public List<RegistroLogResponse> listar(String modulo, String q) {
        Specification<RegistroLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (modulo != null && !modulo.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("modulo")), modulo.trim().toUpperCase(Locale.ROOT)));
            }
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("accion")), patron),
                        cb.like(cb.lower(root.get("referencia")), patron),
                        cb.like(cb.lower(root.get("detalle")), patron)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return repository
                .findAll(spec, PageRequest.of(0, 120, Sort.by(Sort.Direction.DESC, "id")))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public String exportarArchivoLog(String modulo, String q) {
        registrar("SISTEMA", "LOG_EXPORTADO", null, "bitacora-inmobiliaria.log",
                "Generación y descarga de archivo de bitácora (.log)");

        List<RegistroLogResponse> filas = listar(modulo, q);
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================================\n");
        sb.append("BITÁCORA DE AUDITORÍA INMOBILIARIA — EDIFICIOS Y DEPARTAMENTOS\n");
        sb.append("Autor del sistema: HUAMANI YATACO, CRISTHIAN FELIX\n");
        sb.append("Generado: ").append(LocalDateTime.now().format(LOG_FMT)).append('\n');
        sb.append("Registros incluidos: ").append(filas.size()).append('\n');
        sb.append("====================================================================================\n\n");

        for (RegistroLogResponse fila : filas) {
            sb.append(fila.fechaHora().format(LOG_FMT))
              .append(" | [").append(fila.nivel()).append("]")
              .append(" | [").append(fila.modulo()).append("]")
              .append(" | ").append(fila.accion())
              .append(fila.entidadId() != null ? " (ID #" + fila.entidadId() + ")" : "")
              .append(" | ").append(fila.referencia())
              .append(" | ").append(fila.detalle())
              .append('\n');
        }
        return sb.toString();
    }

    private RegistroLogResponse toResponse(RegistroLog entity) {
        return new RegistroLogResponse(
                entity.getId(),
                entity.getModulo(),
                entity.getAccion(),
                entity.getEntidadId(),
                entity.getReferencia(),
                entity.getDetalle(),
                entity.getNivel(),
                entity.getFechaHora()
        );
    }

    private String normalizar(String val, String fallback, int max) {
        if (val == null || val.isBlank()) {
            return fallback;
        }
        String limpio = val.trim().replaceAll("\\s+", " ");
        return limpio.length() > max ? limpio.substring(0, max) : limpio;
    }
}
