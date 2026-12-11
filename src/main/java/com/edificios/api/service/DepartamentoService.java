package com.edificios.api.service;

import com.edificios.api.dto.DepartamentoRequest;
import com.edificios.api.dto.DepartamentoResponse;
import com.edificios.api.dto.ResumenInmueblesResponse;
import com.edificios.api.exception.BusinessConflictException;
import com.edificios.api.exception.ResourceNotFoundException;
import com.edificios.api.model.Departamento;
import com.edificios.api.model.Edificio;
import com.edificios.api.model.EstadoDepartamento;
import com.edificios.api.model.TipoArchivoDepartamento;
import com.edificios.api.repository.DepartamentoArchivoRepository;
import com.edificios.api.repository.DepartamentoArchivoRepository.ArchivoMetaView;
import com.edificios.api.repository.DepartamentoRepository;
import com.edificios.api.repository.EdificioRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DepartamentoService {

    private final DepartamentoRepository departamentoRepository;
    private final EdificioRepository edificioRepository;
    private final DepartamentoArchivoRepository archivoRepository;
    private final ActividadLogService logService;

    public DepartamentoService(
            DepartamentoRepository departamentoRepository,
            EdificioRepository edificioRepository,
            DepartamentoArchivoRepository archivoRepository,
            ActividadLogService logService
    ) {
        this.departamentoRepository = departamentoRepository;
        this.edificioRepository = edificioRepository;
        this.archivoRepository = archivoRepository;
        this.logService = logService;
    }

    public List<DepartamentoResponse> listar(
            String q,
            Long idEdificio,
            EstadoDepartamento estado,
            Integer minHabitaciones,
            Integer minBanos,
            BigDecimal precioMax
    ) {
        Specification<Departamento> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String patron = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("edificio").get("direccion")), patron),
                        cb.like(cb.lower(root.get("edificio").get("encargado")), patron),
                        cb.like(cb.lower(cb.coalesce(root.get("descripcion"), "")), patron)
                ));
            }
            if (idEdificio != null) {
                predicates.add(cb.equal(root.get("edificio").get("idEdificio"), idEdificio));
            }
            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }
            if (minHabitaciones != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("cantidadHabitaciones"), minHabitaciones));
            }
            if (minBanos != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("cantidadBanos"), minBanos));
            }
            if (precioMax != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("precioAlquiler"), precioMax));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        List<Departamento> lista = departamentoRepository.findAll(
                spec, Sort.by(Sort.Direction.DESC, "idDepartamento")
        );
        Map<Long, Map<TipoArchivoDepartamento, ArchivoMetaView>> metas = cargarMetas(lista);
        return lista.stream()
                .map(d -> toResponse(d, metas.get(d.getIdDepartamento())))
                .toList();
    }

    public DepartamentoResponse obtenerPorId(Long idDepartamento) {
        Departamento depto = departamentoRepository.findWithEdificioByIdDepartamento(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));
        Map<Long, Map<TipoArchivoDepartamento, ArchivoMetaView>> metas = cargarMetas(List.of(depto));
        return toResponse(depto, metas.get(idDepartamento));
    }

    public ResumenInmueblesResponse obtenerResumen() {
        BigDecimal promedio = departamentoRepository.promedioPrecioPorEstado(EstadoDepartamento.DISPONIBLE);
        return new ResumenInmueblesResponse(
                edificioRepository.count(),
                departamentoRepository.count(),
                departamentoRepository.countByEstado(EstadoDepartamento.DISPONIBLE),
                departamentoRepository.countByEstado(EstadoDepartamento.ALQUILADO),
                archivoRepository.countByTipo(TipoArchivoDepartamento.DOCUMENTO),
                promedio != null ? promedio.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO
        );
    }

    @Transactional
    public DepartamentoResponse crear(DepartamentoRequest request) {
        Edificio edificio = edificioRepository.findById(request.idEdificio())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el edificio con ID " + request.idEdificio()
                ));

        validarCupoEnEdificio(edificio);

        Departamento depto = new Departamento(
                request.cantidadHabitaciones(),
                request.cantidadBanos(),
                request.precioAlquiler(),
                request.estado(),
                edificio,
                limpiarOpcional(request.descripcion())
        );

        Departamento guardado = departamentoRepository.save(depto);
        logService.registrar("DEPARTAMENTO", "CREADO", guardado.getIdDepartamento(), edificio.getDireccion(),
                guardado.getCantidadHabitaciones() + " hab. · S/ " + guardado.getPrecioAlquiler()
                        + " (" + guardado.getEstado().getEtiqueta() + ")");
        return toResponse(guardado, Map.of());
    }

    @Transactional
    public DepartamentoResponse actualizar(Long idDepartamento, DepartamentoRequest request) {
        Departamento depto = departamentoRepository.findWithEdificioByIdDepartamento(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));

        Edificio edificio = edificioRepository.findById(request.idEdificio())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró el edificio con ID " + request.idEdificio()
                ));

        if (!depto.getEdificio().getIdEdificio().equals(edificio.getIdEdificio())) {
            validarCupoEnEdificio(edificio);
        }

        depto.setCantidadHabitaciones(request.cantidadHabitaciones());
        depto.setCantidadBanos(request.cantidadBanos());
        depto.setPrecioAlquiler(request.precioAlquiler());
        depto.setEstado(request.estado());
        depto.setEdificio(edificio);
        depto.setDescripcion(limpiarOpcional(request.descripcion()));

        Departamento guardado = departamentoRepository.save(depto);
        logService.registrar("DEPARTAMENTO", "ACTUALIZADO", guardado.getIdDepartamento(), edificio.getDireccion(),
                guardado.getCantidadHabitaciones() + " hab. · S/ " + guardado.getPrecioAlquiler()
                        + " (" + guardado.getEstado().getEtiqueta() + ")");
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(idDepartamento));
    }

    @Transactional
    public DepartamentoResponse alquilar(Long idDepartamento) {
        Departamento depto = departamentoRepository.findWithEdificioByIdDepartamento(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));

        if (depto.getEstado() == EstadoDepartamento.ALQUILADO || depto.getEstado() == EstadoDepartamento.MANTENIMIENTO) {
            throw new BusinessConflictException(
                    "El departamento #" + idDepartamento + " no se puede alquilar porque su estado actual es "
                            + depto.getEstado().getEtiqueta() + "."
            );
        }

        depto.setEstado(EstadoDepartamento.ALQUILADO);
        Departamento guardado = departamentoRepository.save(depto);
        logService.registrar("DEPARTAMENTO", "ALQUILADO", guardado.getIdDepartamento(),
                guardado.getEdificio().getDireccion(),
                "Contrato activado por S/ " + guardado.getPrecioAlquiler() + "/mes.");
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(idDepartamento));
    }

    @Transactional
    public DepartamentoResponse liberar(Long idDepartamento) {
        Departamento depto = departamentoRepository.findWithEdificioByIdDepartamento(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));

        if (depto.getEstado() == EstadoDepartamento.DISPONIBLE) {
            throw new BusinessConflictException("El departamento #" + idDepartamento + " ya se encuentra disponible.");
        }

        depto.setEstado(EstadoDepartamento.DISPONIBLE);
        Departamento guardado = departamentoRepository.save(depto);
        logService.registrar("DEPARTAMENTO", "LIBERADO", guardado.getIdDepartamento(),
                guardado.getEdificio().getDireccion(),
                "Unidad liberada y marcada como Disponible.");
        return toResponse(guardado, cargarMetas(List.of(guardado)).get(idDepartamento));
    }

    @Transactional
    public void eliminar(Long idDepartamento) {
        Departamento depto = departamentoRepository.findWithEdificioByIdDepartamento(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));
        String direccion = depto.getEdificio().getDireccion();
        archivoRepository.deleteByDepartamentoIdDepartamento(idDepartamento);
        departamentoRepository.deleteById(idDepartamento);
        logService.registrar("DEPARTAMENTO", "ELIMINADO", idDepartamento, direccion,
                "Departamento eliminado junto con sus archivos adjuntos.");
    }

    private void validarCupoEnEdificio(Edificio edificio) {
        long actuales = departamentoRepository.countByEdificioIdEdificio(edificio.getIdEdificio());
        if (actuales >= edificio.getCantidadDepartamentos()) {
            throw new BusinessConflictException(
                    "El edificio '" + edificio.getDireccion() + "' ya alcanzó su capacidad máxima de "
                            + edificio.getCantidadDepartamentos() + " departamento(s)."
            );
        }
    }

    private Map<Long, Map<TipoArchivoDepartamento, ArchivoMetaView>> cargarMetas(List<Departamento> deptos) {
        if (deptos.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = deptos.stream().map(Departamento::getIdDepartamento).toList();
        Map<Long, Map<TipoArchivoDepartamento, ArchivoMetaView>> mapa = new HashMap<>();
        for (ArchivoMetaView meta : archivoRepository.findMetasByDepartamentoIds(ids)) {
            mapa.computeIfAbsent(meta.getIdDepartamento(), k -> new EnumMap<>(TipoArchivoDepartamento.class))
                    .put(meta.getTipo(), meta);
        }
        return mapa;
    }

    private DepartamentoResponse toResponse(
            Departamento depto,
            Map<TipoArchivoDepartamento, ArchivoMetaView> metas
    ) {
        ArchivoMetaView foto = metas == null ? null : metas.get(TipoArchivoDepartamento.FOTO);
        ArchivoMetaView doc = metas == null ? null : metas.get(TipoArchivoDepartamento.DOCUMENTO);
        String fotoVersion = foto == null
                ? null
                : String.valueOf(foto.getActualizadoEn().toInstant(ZoneOffset.UTC).toEpochMilli());

        return new DepartamentoResponse(
                depto.getIdDepartamento(),
                depto.getCantidadHabitaciones(),
                depto.getCantidadBanos(),
                depto.getPrecioAlquiler(),
                depto.getEstado(),
                depto.getEstado().getEtiqueta(),
                depto.getEdificio().getIdEdificio(),
                depto.getEdificio().getDireccion(),
                depto.getEdificio().getTelefono(),
                depto.getEdificio().getEncargado(),
                depto.getDescripcion(),
                foto != null,
                fotoVersion,
                doc != null,
                doc != null ? doc.getNombreOriginal() : null,
                doc != null ? doc.getContentType() : null,
                doc != null ? doc.getTamanoBytes() : null,
                depto.getCreadoEn(),
                depto.getActualizadoEn()
        );
    }

    private String limpiarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
