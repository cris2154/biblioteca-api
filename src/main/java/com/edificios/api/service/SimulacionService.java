package com.edificios.api.service;

import com.edificios.api.dto.SimulacionResponse;
import com.edificios.api.model.Departamento;
import com.edificios.api.model.DepartamentoArchivo;
import com.edificios.api.model.Edificio;
import com.edificios.api.model.EdificioFoto;
import com.edificios.api.model.EstadoDepartamento;
import com.edificios.api.model.TipoArchivoDepartamento;
import com.edificios.api.repository.DepartamentoArchivoRepository;
import com.edificios.api.repository.DepartamentoRepository;
import com.edificios.api.repository.EdificioFotoRepository;
import com.edificios.api.repository.EdificioRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SimulacionService {

    private static final List<String> ZONAS = List.of(
            "Av. El Golf 620, La Molina",
            "Calle Las Camelias 380, San Isidro",
            "Av. Sucre 910, Pueblo Libre",
            "Malecón Cisneros 740, Miraflores",
            "Av. Brasil 1840, Magdalena del Mar"
    );

    private static final List<String> ENCARGADOS = List.of(
            "Mariana Soto", "Diego Navarro", "Valeria Quispe", "Andrés Paredes", "Camila Mendoza"
    );

    private final AtomicInteger secuencia = new AtomicInteger(1);

    private final EdificioRepository edificioRepository;
    private final EdificioFotoRepository edificioFotoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final DepartamentoArchivoRepository deptoArchivoRepository;
    private final ActividadLogService logService;

    public SimulacionService(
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
    public SimulacionResponse generarLoteSimulado() {
        int n = secuencia.getAndIncrement();
        String baseZona = ZONAS.get((n - 1) % ZONAS.size());
        String direccion = edificioRepository.existsByDireccionIgnoreCase(baseZona)
                ? baseZona + " · Torre " + (edificioRepository.count() + n)
                : baseZona;
        String encargado = ENCARGADOS.get((n - 1) % ENCARGADOS.size());
        String telefono = "+51 9" + String.format("%02d", (30 + n) % 99) + " 410 " + String.format("%03d", (100 + n * 17) % 999);

        Edificio edificio = edificioRepository.save(new Edificio(direccion, telefono, encargado, 10));
        String fotoEdificioNombre = "edificio-" + (((n - 1) % 3) + 1) + ".webp";
        byte[] fotoEdificio = leerRecurso("seed-images/" + fotoEdificioNombre);
        if (fotoEdificio != null) {
            edificioFotoRepository.save(new EdificioFoto(edificio, fotoEdificioNombre, "image/webp", fotoEdificio));
        }

        Departamento sim1 = new Departamento(
                2,
                2,
                new BigDecimal(2150 + (n % 4) * 150).setScale(2),
                EstadoDepartamento.DISPONIBLE,
                edificio,
                "Unidad simulada #" + n + ": sala iluminada, cocina americana, acabados en cuarzo y balcón."
        );
        Departamento sim2 = new Departamento(
                3,
                2,
                new BigDecimal(2950 + (n % 3) * 200).setScale(2),
                EstadoDepartamento.RESERVADO,
                edificio,
                "Departamento familiar simulado con 3 habitaciones, zona de estudio y estacionamiento doble."
        );
        departamentoRepository.saveAll(List.of(sim1, sim2));

        guardarFotoDepto(sim1, "depto-estudio.webp");
        guardarFotoDepto(sim2, "depto-terraza.webp");

        String ficha = """
                FICHA DE SIMULACIÓN INMOBILIARIA — ÁUREA INMOBILIARIA
                Edificio: %s
                Encargado: %s (%s)

                Unidad #%d (Simulada):
                - 2 habitaciones · 2 baños · Estado: Disponible
                - Renta mensual estimada: S/ %s
                - Incluye medidores independientes y acceso digital a portería.
                """.formatted(direccion, encargado, telefono, sim1.getIdDepartamento(), sim1.getPrecioAlquiler());

        deptoArchivoRepository.save(new DepartamentoArchivo(
                sim1,
                TipoArchivoDepartamento.DOCUMENTO,
                "ficha-simulada-" + sim1.getIdDepartamento() + ".txt",
                "text/plain; charset=utf-8",
                ficha.getBytes(StandardCharsets.UTF_8)
        ));

        logService.registrar(
                "SISTEMA",
                "SIMULACION_GENERADA",
                edificio.getIdEdificio(),
                direccion,
                "Lote de simulación agregado: 1 edificio y 2 departamentos con fotos WebP y ficha TXT."
        );

        return new SimulacionResponse(
                1,
                2,
                direccion,
                "Simulación generada: edificio '" + direccion + "' con 2 departamentos de prueba."
        );
    }

    private void guardarFotoDepto(Departamento depto, String nombre) {
        byte[] bytes = leerRecurso("seed-images/" + nombre);
        if (bytes != null) {
            deptoArchivoRepository.save(new DepartamentoArchivo(
                    depto, TipoArchivoDepartamento.FOTO, nombre, "image/webp", bytes
            ));
        }
    }

    private byte[] leerRecurso(String path) {
        ClassPathResource recurso = new ClassPathResource(path);
        if (!recurso.exists()) {
            return null;
        }
        try (InputStream in = recurso.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException ex) {
            return null;
        }
    }
}
