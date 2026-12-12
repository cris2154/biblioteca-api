package com.edificios.api.service;

import com.edificios.api.dto.EdificioRequest;
import com.edificios.api.dto.EdificioResponse;
import com.edificios.api.exception.BusinessConflictException;
import com.edificios.api.exception.ResourceNotFoundException;
import com.edificios.api.model.Edificio;
import com.edificios.api.model.EstadoDepartamento;
import com.edificios.api.repository.DepartamentoRepository;
import com.edificios.api.repository.EdificioFotoRepository;
import com.edificios.api.repository.EdificioFotoRepository.FotoMetaView;
import com.edificios.api.repository.EdificioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class EdificioService {

    private final EdificioRepository edificioRepository;
    private final DepartamentoRepository departamentoRepository;
    private final EdificioFotoRepository fotoRepository;
    private final ActividadLogService logService;

    public EdificioService(
            EdificioRepository edificioRepository,
            DepartamentoRepository departamentoRepository,
            EdificioFotoRepository fotoRepository,
            ActividadLogService logService
    ) {
        this.edificioRepository = edificioRepository;
        this.departamentoRepository = departamentoRepository;
        this.fotoRepository = fotoRepository;
        this.logService = logService;
    }

    public List<EdificioResponse> listar(String q) {
        List<Edificio> edificios = (q == null || q.isBlank())
                ? edificioRepository.findAllByOrderByDireccionAsc()
                : edificioRepository.findByDireccionContainingIgnoreCaseOrEncargadoContainingIgnoreCaseOrderByDireccionAsc(
                        q.trim(), q.trim()
                );

        Map<Long, FotoMetaView> fotos = cargarFotos(edificios);
        return edificios.stream()
                .map(e -> toResponse(e, fotos.get(e.getIdEdificio())))
                .toList();
    }

    public EdificioResponse obtenerPorId(Long idEdificio) {
        Edificio edificio = buscarEntidad(idEdificio);
        FotoMetaView foto = cargarFotos(List.of(edificio)).get(idEdificio);
        return toResponse(edificio, foto);
    }

    @Transactional
    public EdificioResponse crear(EdificioRequest request) {
        String direccionLimpia = request.direccion().trim();
        if (edificioRepository.existsByDireccionIgnoreCase(direccionLimpia)) {
            throw new BusinessConflictException("Ya existe un edificio registrado en la dirección: " + direccionLimpia);
        }

        Edificio edificio = new Edificio(
                direccionLimpia,
                request.telefono().trim(),
                request.encargado().trim(),
                request.cantidadDepartamentos()
        );
        Edificio guardado = edificioRepository.save(edificio);
        logService.registrar("EDIFICIO", "CREADO", guardado.getIdEdificio(), guardado.getDireccion(),
                "Encargado: " + guardado.getEncargado() + " | Capacidad: " + guardado.getCantidadDepartamentos());
        return toResponse(guardado, null);
    }

    @Transactional
    public EdificioResponse actualizar(Long idEdificio, EdificioRequest request) {
        Edificio edificio = buscarEntidad(idEdificio);
        String direccionLimpia = request.direccion().trim();

        if (edificioRepository.existsByDireccionIgnoreCaseAndIdEdificioNot(direccionLimpia, idEdificio)) {
            throw new BusinessConflictException("Ya existe otro edificio registrado en: " + direccionLimpia);
        }

        long registrados = departamentoRepository.countByEdificioIdEdificio(idEdificio);
        if (request.cantidadDepartamentos() < registrados) {
            throw new BusinessConflictException(
                    "No puede reducir cantidadDepartamentos a " + request.cantidadDepartamentos()
                            + " porque el edificio ya tiene " + registrados + " departamento(s) registrados."
            );
        }

        edificio.setDireccion(direccionLimpia);
        edificio.setTelefono(request.telefono().trim());
        edificio.setEncargado(request.encargado().trim());
        edificio.setCantidadDepartamentos(request.cantidadDepartamentos());

        Edificio guardado = edificioRepository.save(edificio);
        logService.registrar("EDIFICIO", "ACTUALIZADO", guardado.getIdEdificio(), guardado.getDireccion(),
                "Encargado: " + guardado.getEncargado() + " | Capacidad: " + guardado.getCantidadDepartamentos());
        return toResponse(guardado, cargarFotos(List.of(guardado)).get(idEdificio));
    }

    @Transactional
    public void eliminar(Long idEdificio) {
        Edificio edificio = buscarEntidad(idEdificio);
        long cantidad = departamentoRepository.countByEdificioIdEdificio(idEdificio);
        if (cantidad > 0) {
            throw new BusinessConflictException(
                    "No se puede eliminar el edificio '" + edificio.getDireccion()
                            + "' porque tiene " + cantidad + " departamento(s) asociado(s)."
            );
        }
        String direccion = edificio.getDireccion();
        fotoRepository.deleteByEdificioIdEdificio(idEdificio);
        edificioRepository.delete(edificio);
        logService.registrar("EDIFICIO", "ELIMINADO", idEdificio, direccion, "Edificio eliminado del registro.");
    }

    public Edificio buscarEntidad(Long idEdificio) {
        return edificioRepository.findById(idEdificio)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el edificio con ID " + idEdificio));
    }

    private Map<Long, FotoMetaView> cargarFotos(List<Edificio> edificios) {
        if (edificios.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = edificios.stream().map(Edificio::getIdEdificio).toList();
        Map<Long, FotoMetaView> mapa = new HashMap<>();
        for (FotoMetaView meta : fotoRepository.findMetasByEdificioIds(ids)) {
            mapa.put(meta.getIdEdificio(), meta);
        }
        return mapa;
    }

    private EdificioResponse toResponse(Edificio edificio, FotoMetaView foto) {
        long registrados = departamentoRepository.countByEdificioIdEdificio(edificio.getIdEdificio());
        long disponibles = departamentoRepository.countByEdificioIdEdificioAndEstado(
                edificio.getIdEdificio(), EstadoDepartamento.DISPONIBLE
        );
        String fotoVersion = foto == null
                ? null
                : String.valueOf(foto.getActualizadoEn().toInstant(ZoneOffset.UTC).toEpochMilli());

        return new EdificioResponse(

                edificio.getIdEdificio(),
                edificio.getDistrito(),
                edificio.getDireccion(),
                edificio.getTelefono(),
                edificio.getEncargado(),
                edificio.getCantidadDepartamentos(),
                registrados,
                disponibles,
                foto != null,
                fotoVersion,
                edificio.getCreadoEn()
        );
    }
}
