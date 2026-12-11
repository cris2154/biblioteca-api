package com.edificios.api.config;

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
import com.edificios.api.service.ActividadLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Carga edificios, departamentos, fotos WebP y fichas técnicas de muestra si las tablas están vacías.
 * Se desactiva con app.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final EdificioRepository edificioRepository;
    private final EdificioFotoRepository edificioFotoRepository;
    private final DepartamentoRepository departamentoRepository;
    private final DepartamentoArchivoRepository deptoArchivoRepository;
    private final ActividadLogService logService;

    public DataSeeder(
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

    @Override
    @Transactional
    public void run(String... args) {
        if (edificioRepository.count() > 0) {
            return;
        }

        Edificio larco = new Edificio("Av. José Larco 450, Miraflores", "+51 987 412 300", "Carlos Mendoza", 12);
        Edificio javierPrado = new Edificio("Av. Javier Prado Oeste 1280, San Isidro", "+51 945 210 884", "Lucía Paredes", 16);
        Edificio grau = new Edificio("Av. Almirante Miguel Grau 312, Barranco", "+51 966 320 119", "Raúl Salazar", 8);
        Edificio salaverry = new Edificio("Av. Gral. Salaverry 2410, Jesús María", "+51 912 840 550", "Elena Torres", 10);
        Edificio benavides = new Edificio("Av. Alfredo Benavides 3480, Santiago de Surco", "+51 971 225 410", "Fernando Rojas", 14);
        Edificio aviacion = new Edificio("Av. Aviación 2750, San Borja", "+51 954 608 112", "Sofía Vargas", 12);

        edificioRepository.saveAll(List.of(larco, javierPrado, grau, salaverry, benavides, aviacion));

        guardarFotoEdificio(larco, "edificio-1.webp");
        guardarFotoEdificio(javierPrado, "edificio-2.webp");
        guardarFotoEdificio(grau, "edificio-3.webp");
        guardarFotoEdificio(salaverry, "edificio-1.webp");
        guardarFotoEdificio(benavides, "edificio-2.webp");
        guardarFotoEdificio(aviacion, "edificio-3.webp");

        Departamento d1 = new Departamento(3, 2, new BigDecimal("2650.00"), EstadoDepartamento.DISPONIBLE, larco,
                "Departamento familiar iluminado con balcón hacia parque, cocina equipada y cochera incluida.");
        Departamento d2 = new Departamento(1, 1, new BigDecimal("1450.00"), EstadoDepartamento.DISPONIBLE, larco,
                "Mini departamento tipo estudio ideal para ejecutivos, a dos cuadras del malecón.");
        Departamento d3 = new Departamento(2, 2, new BigDecimal("2100.00"), EstadoDepartamento.ALQUILADO, larco,
                "Departamento esquinero con vista panorámica y dos baños completos.");
        Departamento d4 = new Departamento(3, 3, new BigDecimal("3400.00"), EstadoDepartamento.DISPONIBLE, javierPrado,
                "Amplia residencia con terraza privada, sala-comedor de concepto abierto y seguridad 24/7.");
        Departamento d5 = new Departamento(2, 2, new BigDecimal("2450.00"), EstadoDepartamento.RESERVADO, javierPrado,
                "Piso intermedio recién remodelado con pisos de roble y walk-in closet.");
        Departamento d6 = new Departamento(1, 1, new BigDecimal("1580.00"), EstadoDepartamento.DISPONIBLE, grau,
                "Loft moderno en zona cultural de Barranco, techos altos y excelente iluminación natural.");
        Departamento d7 = new Departamento(2, 1, new BigDecimal("1850.00"), EstadoDepartamento.MANTENIMIENTO, grau,
                "Unidad en renovación de acabados y pintura integral, disponible el próximo mes.");
        Departamento d8 = new Departamento(3, 2, new BigDecimal("2200.00"), EstadoDepartamento.DISPONIBLE, salaverry,
                "Cómodo departamento frente a áreas verdes, cerca de universidades y centros comerciales.");
        Departamento d9 = new Departamento(4, 3, new BigDecimal("4250.00"), EstadoDepartamento.DISPONIBLE, javierPrado,
                "Penthouse dúplex con área de parrilla, sala de estar familiar y vista al parque.");
        Departamento d10 = new Departamento(3, 2, new BigDecimal("2790.00"), EstadoDepartamento.ALQUILADO, benavides,
                "Departamento esquinero en Surco con cocina cerrada, cuarto de servicio y 2 cocheras.");
        Departamento d11 = new Departamento(2, 2, new BigDecimal("2050.00"), EstadoDepartamento.DISPONIBLE, benavides,
                "Departamento funcional a pasos de estación de tren y centros empresariales.");
        Departamento d12 = new Departamento(3, 2, new BigDecimal("2580.00"), EstadoDepartamento.DISPONIBLE, aviacion,
                "Residencia tranquila en San Borja frente a alameda, acabados de porcelanato y balcón.");
        Departamento d13 = new Departamento(1, 1, new BigDecimal("1620.00"), EstadoDepartamento.RESERVADO, aviacion,
                "Estudio amoblado ideal para estancias corporativas, internet fibra y lavaseca.");
        Departamento d14 = new Departamento(2, 2, new BigDecimal("2320.00"), EstadoDepartamento.MANTENIMIENTO, salaverry,
                "Unidad en mantenimiento preventivo de grifería y luminarias LED.");

        departamentoRepository.saveAll(List.of(
                d1, d2, d3, d4, d5, d6, d7, d8, d9, d10, d11, d12, d13, d14
        ));

        guardarFotoDepto(d1, "depto-familiar.webp");
        guardarFotoDepto(d2, "depto-estudio.webp");
        guardarFotoDepto(d3, "depto-terraza.webp");
        guardarFotoDepto(d4, "depto-terraza.webp");
        guardarFotoDepto(d5, "depto-familiar.webp");
        guardarFotoDepto(d6, "depto-estudio.webp");
        guardarFotoDepto(d7, "depto-familiar.webp");
        guardarFotoDepto(d8, "depto-terraza.webp");
        guardarFotoDepto(d9, "depto-terraza.webp");
        guardarFotoDepto(d10, "depto-familiar.webp");
        guardarFotoDepto(d11, "depto-estudio.webp");
        guardarFotoDepto(d12, "depto-familiar.webp");
        guardarFotoDepto(d13, "depto-estudio.webp");
        guardarFotoDepto(d14, "depto-terraza.webp");

        deptoArchivoRepository.saveAll(List.of(
                crearDoc(d1, "ficha-tecnica-larco-3hab.txt", """
                        FICHA TÉCNICA DE ALQUILER — DEPARTAMENTO #1
                        Edificio: Av. José Larco 450, Miraflores
                        Encargado: Carlos Mendoza (+51 987 412 300)

                        Distribución:
                        - 3 habitaciones con clósets empotrados
                        - 2 baños completos con tablero de cuarzo
                        - Sala comedor con mampara hacia terraza arbolada
                        - Cocina equipada y lavandería independiente

                        Condiciones de contrato:
                        - Precio mensual: S/ 2,650.00
                        - Garantía 2x1 · Contrato mínimo 12 meses
                        """),
                crearDoc(d4, "contrato-modelo-sanisidro.txt", """
                        RESUMEN DE CONDICIONES — RESIDENCIAL SAN ISIDRO
                        Edificio: Av. Javier Prado Oeste 1280, San Isidro
                        Encargado: Lucía Paredes (+51 945 210 884)

                        Detalles de la unidad:
                        - 3 habitaciones · 3 baños · Terraza privada
                        - Precio de alquiler: S/ 3,400.00 mensuales
                        - Incluye vigilancia 24/7, gimnasio y sala coworking.
                        """),
                crearDoc(d6, "reglamento-barranco-loft.txt", """
                        GUÍA DEL RESIDENTE — BARRANCO LOFT
                        Edificio: Av. Almirante Miguel Grau 312, Barranco
                        Encargado: Raúl Salazar (+51 966 320 119)

                        - 1 habitación · 1 baño · S/ 1,580.00
                        - Pet-friendly (mascotas pequeñas permitidas)
                        - Estacionamiento de bicicletas en sótano 1.
                        """),
                crearDoc(d9, "ficha-penthouse-sanisidro.txt", """
                        FICHA EJECUTIVA — PENTHOUSE DÚPLEX #9
                        Edificio: Av. Javier Prado Oeste 1280, San Isidro
                        Encargado: Lucía Paredes (+51 945 210 884)

                        - 4 habitaciones · 3 baños · S/ 4,250.00 / mes
                        - Terraza privada con zona BBQ y 2 estacionamientos techados.
                        """),
                crearDoc(d12, "condiciones-sanborja-3hab.txt", """
                        RESUMEN DE ALQUILER — ALAMEDA SAN BORJA #12
                        Edificio: Av. Aviación 2750, San Borja
                        Encargado: Sofía Vargas (+51 954 608 112)

                        - 3 habitaciones · 2 baños · S/ 2,580.00 / mes
                        - Vigilancia 24 horas y medidores independientes de servicios.
                        """)
        ));

        logService.registrar(
                "SISTEMA",
                "CARGA_INICIAL",
                null,
                "DataSeeder",
                "Datos inmobiliarios inicializados: " + edificioRepository.count() + " edificios, "
                        + departamentoRepository.count() + " departamentos, fotos WebP y contratos."
        );
        logService.registrar("EDIFICIO", "CREADO", larco.getIdEdificio(), larco.getDireccion(),
                "Encargado: " + larco.getEncargado() + " | Capacidad: " + larco.getCantidadDepartamentos());
        logService.registrar("EDIFICIO", "CREADO", benavides.getIdEdificio(), benavides.getDireccion(),
                "Encargado: " + benavides.getEncargado() + " | Capacidad: " + benavides.getCantidadDepartamentos());
        logService.registrar("DEPARTAMENTO", "ALQUILADO", d3.getIdDepartamento(), larco.getDireccion(),
                "Contrato vigente por S/ " + d3.getPrecioAlquiler() + "/mes.");
        logService.registrar("DEPARTAMENTO", "ALQUILADO", d10.getIdDepartamento(), benavides.getDireccion(),
                "Contrato corporativo por S/ " + d10.getPrecioAlquiler() + "/mes.");
        log.info("Datos inmobiliarios sembrados: {} edificios y {} departamentos",
                edificioRepository.count(), departamentoRepository.count());
    }

    private void guardarFotoEdificio(Edificio edificio, String nombre) {
        byte[] bytes = leerRecurso("seed-images/" + nombre);
        if (bytes != null) {
            edificioFotoRepository.save(new EdificioFoto(edificio, nombre, "image/webp", bytes));
        }
    }

    private void guardarFotoDepto(Departamento depto, String nombre) {
        byte[] bytes = leerRecurso("seed-images/" + nombre);
        if (bytes != null) {
            deptoArchivoRepository.save(new DepartamentoArchivo(
                    depto, TipoArchivoDepartamento.FOTO, nombre, "image/webp", bytes
            ));
        }
    }

    private DepartamentoArchivo crearDoc(Departamento depto, String nombre, String contenido) {
        return new DepartamentoArchivo(
                depto,
                TipoArchivoDepartamento.DOCUMENTO,
                nombre,
                "text/plain; charset=utf-8",
                contenido.getBytes(StandardCharsets.UTF_8)
        );
    }

    private byte[] leerRecurso(String path) {
        ClassPathResource recurso = new ClassPathResource(path);
        if (!recurso.exists()) {
            return null;
        }
        try (InputStream in = recurso.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException ex) {
            log.warn("No se pudo leer el recurso semilla {}: {}", path, ex.getMessage());
            return null;
        }
    }
}
