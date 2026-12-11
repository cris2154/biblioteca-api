package com.edificios.api.service;

import com.edificios.api.exception.ResourceNotFoundException;
import com.edificios.api.model.Departamento;
import com.edificios.api.model.DepartamentoArchivo;
import com.edificios.api.model.Edificio;
import com.edificios.api.model.EdificioFoto;
import com.edificios.api.model.TipoArchivoDepartamento;
import com.edificios.api.repository.DepartamentoArchivoRepository;
import com.edificios.api.repository.DepartamentoRepository;
import com.edificios.api.repository.EdificioFotoRepository;
import com.edificios.api.repository.EdificioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class InmuebleArchivoService {

    public static final long MAX_FOTO_BYTES = 1_048_576L; // 1 MB (en UI se optimiza a WebP)
    public static final long MAX_DOCUMENTO_BYTES = 3_145_728L; // 3 MB (PDF, TXT, MD, imagen)

    private static final Set<String> MIME_FOTO = Set.of(
            "image/webp", "image/jpeg", "image/png", "image/gif"
    );
    private static final Set<String> MIME_DOCUMENTO = Set.of(
            "application/pdf", "text/plain", "text/markdown",
            "image/webp", "image/jpeg", "image/png"
    );

    private final EdificioRepository edificioRepository;
    private final EdificioFotoRepository edificioFotoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final DepartamentoArchivoRepository deptoArchivoRepository;
    private final ActividadLogService logService;

    public InmuebleArchivoService(
            EdificioRepository edificioRepository,
            EdificioFotoRepository edificioFotoRepository,
            DepartamentoRepository departamentoRepository,
            DepartamentoArchivoRepository deptoArchivoRepository,
            ActividadLogService logService
    ) {
        this.edificioRepository = edificioRepository;
        this.edificioFotoRepository = edificioFotoRepository;
        this.departamentoRepository = departamentoRepository;
        this.deptoArchivoRepository = deptoArchivoRepository;
        this.logService = logService;
    }

    @Transactional
    public void guardarFotoEdificio(Long idEdificio, MultipartFile file) {
        ArchivoValidado validado = validar(file, MAX_FOTO_BYTES, true);
        Edificio edificio = edificioRepository.findById(idEdificio)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el edificio con ID " + idEdificio));

        EdificioFoto foto = edificioFotoRepository.findByEdificioIdEdificio(idEdificio)
                .orElseGet(() -> new EdificioFoto(edificio, validado.nombre(), validado.contentType(), validado.bytes()));

        foto.setNombreOriginal(validado.nombre());
        foto.setContentType(validado.contentType());
        foto.setDatos(validado.bytes());
        edificioFotoRepository.save(foto);
        logService.registrar("ARCHIVO", "FOTO_EDIFICIO", idEdificio, edificio.getDireccion(),
                validado.nombre() + " (" + validado.bytes().length + " bytes, " + validado.contentType() + ")");
    }

    public EdificioFoto obtenerFotoEdificio(Long idEdificio) {
        return edificioFotoRepository.findByEdificioIdEdificio(idEdificio)
                .orElseThrow(() -> new ResourceNotFoundException("Este edificio no tiene foto cargada."));
    }

    @Transactional
    public void eliminarFotoEdificio(Long idEdificio) {
        if (!edificioRepository.existsById(idEdificio)) {
            throw new ResourceNotFoundException("No se encontró el edificio con ID " + idEdificio);
        }
        edificioFotoRepository.deleteByEdificioIdEdificio(idEdificio);
    }

    @Transactional
    public void guardarArchivoDepartamento(Long idDepartamento, TipoArchivoDepartamento tipo, MultipartFile file) {
        long max = (tipo == TipoArchivoDepartamento.FOTO) ? MAX_FOTO_BYTES : MAX_DOCUMENTO_BYTES;
        ArchivoValidado validado = validar(file, max, tipo == TipoArchivoDepartamento.FOTO);
        Departamento depto = departamentoRepository.findById(idDepartamento)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento));

        DepartamentoArchivo archivo = deptoArchivoRepository
                .findByDepartamentoIdDepartamentoAndTipo(idDepartamento, tipo)
                .orElseGet(() -> new DepartamentoArchivo(
                        depto, tipo, validado.nombre(), validado.contentType(), validado.bytes()
                ));

        archivo.setNombreOriginal(validado.nombre());
        archivo.setContentType(validado.contentType());
        archivo.setDatos(validado.bytes());
        deptoArchivoRepository.save(archivo);
        logService.registrar(
                "ARCHIVO",
                tipo == TipoArchivoDepartamento.FOTO ? "FOTO_DEPTO" : "DOCUMENTO_SUBIDO",
                idDepartamento,
                validado.nombre(),
                validado.bytes().length + " bytes · " + validado.contentType()
        );
    }

    public DepartamentoArchivo obtenerArchivoDepartamento(Long idDepartamento, TipoArchivoDepartamento tipo) {
        return deptoArchivoRepository.findByDepartamentoIdDepartamentoAndTipo(idDepartamento, tipo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        tipo == TipoArchivoDepartamento.FOTO
                                ? "Este departamento no tiene foto cargada."
                                : "Este departamento no tiene documento adjunto cargado."
                ));
    }

    @Transactional
    public void eliminarArchivoDepartamento(Long idDepartamento, TipoArchivoDepartamento tipo) {
        if (!departamentoRepository.existsById(idDepartamento)) {
            throw new ResourceNotFoundException("No se encontró el departamento con ID " + idDepartamento);
        }
        deptoArchivoRepository.deleteByDepartamentoIdDepartamentoAndTipo(idDepartamento, tipo);
    }

    private ArchivoValidado validar(MultipartFile file, long maxBytes, boolean soloImagen) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un archivo no vacío.");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException(
                    "El archivo excede el máximo permitido (" + (maxBytes / (1024 * 1024)) + " MB)."
            );
        }
        String nombre = sanitizarNombre(file.getOriginalFilename(), soloImagen ? "foto.webp" : "documento");
        String contentType = resolverContentType(file.getContentType(), nombre, soloImagen);
        try {
            return new ArchivoValidado(nombre, contentType, file.getBytes());
        } catch (IOException ex) {
            throw new IllegalArgumentException("No se pudo leer el contenido del archivo subido.");
        }
    }

    private String resolverContentType(String rawMime, String nombre, boolean soloImagen) {
        String mime = rawMime == null ? "" : rawMime.split(";")[0].trim().toLowerCase(Locale.ROOT);
        if ("image/jpg".equals(mime)) mime = "image/jpeg";
        String lowerName = nombre.toLowerCase(Locale.ROOT);

        if (soloImagen) {
            if (MIME_FOTO.contains(mime)) return mime;
            if (lowerName.endsWith(".webp")) return "image/webp";
            if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) return "image/jpeg";
            if (lowerName.endsWith(".png")) return "image/png";
            throw new IllegalArgumentException("La imagen debe estar en formato WebP, JPG, PNG o GIF.");
        }

        if ("text/x-markdown".equals(mime) || "text/plain".equals(mime)
                || lowerName.endsWith(".md") || lowerName.endsWith(".txt")) {
            return "text/plain; charset=utf-8";
        }
        if ("application/pdf".equals(mime) || ("application/octet-stream".equals(mime) && lowerName.endsWith(".pdf"))) {
            return "application/pdf";
        }
        if (MIME_DOCUMENTO.contains(mime)) {
            return mime;
        }
        throw new IllegalArgumentException("Formato no admitido. Sube PDF, TXT, MD o imagen (WebP/JPG/PNG).");
    }

    private String sanitizarNombre(String original, String fallback) {
        String base = (original == null || original.isBlank()) ? fallback : original.replace('\\', '/');
        int idx = base.lastIndexOf('/');
        if (idx >= 0) {
            base = base.substring(idx + 1);
        }
        String limpio = base.replaceAll("[^A-Za-z0-9._-]", "_");
        if (limpio.length() > 160) {
            limpio = limpio.substring(limpio.length() - 160);
        }
        return limpio.isBlank() ? fallback : limpio;
    }

    private record ArchivoValidado(String nombre, String contentType, byte[] bytes) {
    }
}
