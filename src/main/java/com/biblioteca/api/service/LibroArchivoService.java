package com.biblioteca.api.service;

import com.biblioteca.api.exception.ResourceNotFoundException;
import com.biblioteca.api.model.Libro;
import com.biblioteca.api.model.LibroArchivo;
import com.biblioteca.api.model.TipoArchivoLibro;
import com.biblioteca.api.repository.LibroArchivoRepository;
import com.biblioteca.api.repository.LibroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class LibroArchivoService {

    public static final long MAX_PORTADA_BYTES = 1_048_576L; // 1 MB (en UI se optimiza a WebP ~30-80 KB)
    public static final long MAX_LECTURA_BYTES = 3_145_728L; // 3 MB (PDF, texto o imagen)

    private static final Set<String> MIME_PORTADA = Set.of(
            "image/webp", "image/jpeg", "image/png", "image/gif"
    );
    private static final Set<String> MIME_LECTURA = Set.of(
            "application/pdf", "text/plain", "text/markdown",
            "image/webp", "image/jpeg", "image/png"
    );

    private final LibroRepository libroRepository;
    private final LibroArchivoRepository archivoRepository;

    public LibroArchivoService(LibroRepository libroRepository, LibroArchivoRepository archivoRepository) {
        this.libroRepository = libroRepository;
        this.archivoRepository = archivoRepository;
    }

    @Transactional
    public void guardarPortada(Long libroId, MultipartFile file) {
        guardar(libroId, TipoArchivoLibro.PORTADA, file, MAX_PORTADA_BYTES);
    }

    @Transactional
    public void guardarLectura(Long libroId, MultipartFile file) {
        guardar(libroId, TipoArchivoLibro.LECTURA, file, MAX_LECTURA_BYTES);
    }

    public LibroArchivo obtener(Long libroId, TipoArchivoLibro tipo) {
        return archivoRepository.findByLibroIdAndTipo(libroId, tipo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        tipo == TipoArchivoLibro.PORTADA
                                ? "Este libro no tiene portada cargada."
                                : "Este libro no tiene archivo adjunto cargado."
                ));
    }

    @Transactional
    public void eliminar(Long libroId, TipoArchivoLibro tipo) {
        if (!libroRepository.existsById(libroId)) {
            throw new ResourceNotFoundException("No se encontró el libro con ID " + libroId);
        }
        archivoRepository.deleteByLibroIdAndTipo(libroId, tipo);
    }

    private void guardar(Long libroId, TipoArchivoLibro tipo, MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar un archivo no vacío.");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException(
                    "El archivo excede el máximo permitido (" + (maxBytes / (1024 * 1024)) + " MB)."
            );
        }

        Libro libro = libroRepository.findById(libroId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el libro con ID " + libroId));

        String nombreLimpio = sanitizarNombre(file.getOriginalFilename(), tipo);
        String contentType = resolverContentType(file.getContentType(), nombreLimpio, tipo);
        byte[] bytes = leerBytes(file);

        LibroArchivo archivo = archivoRepository.findByLibroIdAndTipo(libroId, tipo)
                .orElseGet(() -> new LibroArchivo(libro, tipo, nombreLimpio, contentType, bytes));

        archivo.setNombreOriginal(nombreLimpio);
        archivo.setContentType(contentType);
        archivo.setDatos(bytes);
        archivoRepository.save(archivo);
    }

    private byte[] leerBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("No se pudo leer el contenido del archivo subido.");
        }
    }

    private String resolverContentType(String rawMime, String nombre, TipoArchivoLibro tipo) {
        String mime = rawMime == null ? "" : rawMime.split(";")[0].trim().toLowerCase(Locale.ROOT);
        String lowerName = nombre.toLowerCase(Locale.ROOT);

        if (tipo == TipoArchivoLibro.PORTADA) {
            if ("image/jpg".equals(mime)) mime = "image/jpeg";
            if (MIME_PORTADA.contains(mime)) {
                return mime;
            }
            if (lowerName.endsWith(".webp")) return "image/webp";
            if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) return "image/jpeg";
            if (lowerName.endsWith(".png")) return "image/png";
            throw new IllegalArgumentException("La portada debe ser una imagen WebP, JPG, PNG o GIF.");
        }

        if ("image/jpg".equals(mime)) mime = "image/jpeg";
        if ("text/x-markdown".equals(mime) || lowerName.endsWith(".md") || lowerName.endsWith(".txt")) {
            return "text/plain; charset=utf-8";
        }
        if ("text/plain".equals(mime)) {
            return "text/plain; charset=utf-8";
        }
        if ("application/pdf".equals(mime) || ("application/octet-stream".equals(mime) && lowerName.endsWith(".pdf"))) {
            return "application/pdf";
        }
        if (MIME_LECTURA.contains(mime)) {
            return mime;
        }
        throw new IllegalArgumentException("Formato no admitido. Sube PDF, TXT, MD o imagen (WebP/JPG/PNG).");
    }

    private String sanitizarNombre(String original, TipoArchivoLibro tipo) {
        String base = (original == null || original.isBlank())
                ? (tipo == TipoArchivoLibro.PORTADA ? "portada.webp" : "documento")
                : original.replace('\\', '/');
        int idx = base.lastIndexOf('/');
        if (idx >= 0) {
            base = base.substring(idx + 1);
        }
        String limpio = base.replaceAll("[^A-Za-z0-9._-]", "_");
        if (limpio.length() > 160) {
            limpio = limpio.substring(limpio.length() - 160);
        }
        return limpio.isBlank() ? "archivo" : limpio;
    }
}
