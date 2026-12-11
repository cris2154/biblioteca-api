package com.biblioteca.api.config;

import com.biblioteca.api.model.Autor;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.model.Libro;
import com.biblioteca.api.model.LibroArchivo;
import com.biblioteca.api.model.TipoArchivoLibro;
import com.biblioteca.api.repository.AutorRepository;
import com.biblioteca.api.repository.LibroArchivoRepository;
import com.biblioteca.api.repository.LibroRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Carga datos iniciales, portadas WebP y guías de lectura de ejemplo si faltan.
 * Se desactiva con app.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final Map<String, String> PORTADAS_SEMILLA = Map.of(
            "978-0307474728", "novela.webp",
            "978-0307387264", "caribe.webp",
            "978-8420633121", "fantasia.webp",
            "978-8420633138", "fantasia.webp",
            "978-1501117015", "novela.webp",
            "978-8497593793", "scifi.webp",
            "978-8435021364", "robot.webp",
            "978-0132350884", "codigo.webp",
            "978-0134494166", "tecnologia.webp",
            "978-8437604640", "poesia.webp"
    );

    private final AutorRepository autorRepository;
    private final LibroRepository libroRepository;
    private final LibroArchivoRepository archivoRepository;

    public DataSeeder(
            AutorRepository autorRepository,
            LibroRepository libroRepository,
            LibroArchivoRepository archivoRepository
    ) {
        this.autorRepository = autorRepository;
        this.libroRepository = libroRepository;
        this.archivoRepository = archivoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (autorRepository.count() == 0) {
            sembrarCatalogoBase();
        }
        if (archivoRepository.countByTipo(TipoArchivoLibro.PORTADA) == 0) {
            sembrarPortadas();
        }
        if (archivoRepository.countByTipo(TipoArchivoLibro.LECTURA) == 0) {
            sembrarLecturas();
        }
    }

    private void sembrarCatalogoBase() {
        Autor garcia = new Autor("Gabriel García Márquez", "Colombiana", 1927,
                "Premio Nobel de Literatura 1982, máximo exponente del realismo mágico.");
        Autor borges = new Autor("Jorge Luis Borges", "Argentina", 1899,
                "Escritor, poeta y ensayista, figura clave de la literatura del siglo XX.");
        Autor allende = new Autor("Isabel Allende", "Chilena", 1942,
                "Novelista chilena, una de las autoras en español más leídas del mundo.");
        Autor asimov = new Autor("Isaac Asimov", "Estadounidense", 1920,
                "Bioquímico y escritor prolífico de ciencia ficción y divulgación científica.");
        Autor martin = new Autor("Robert C. Martin", "Estadounidense", 1952,
                "Ingeniero de software, autor de referencia sobre código limpio y arquitectura.");
        Autor neruda = new Autor("Pablo Neruda", "Chilena", 1904,
                "Poeta chileno, Premio Nobel de Literatura 1971.");

        autorRepository.saveAll(List.of(garcia, borges, allende, asimov, martin, neruda));

        libroRepository.saveAll(List.of(
                new Libro("Cien años de soledad", "978-0307474728", 1967, GeneroLibro.NOVELA, 5, garcia,
                        "Crónica de siete generaciones de la familia Buendía en el pueblo mítico de Macondo."),
                new Libro("El amor en los tiempos del cólera", "978-0307387264", 1985, GeneroLibro.NOVELA, 3, garcia,
                        "Historia de un amor paciente que atraviesa más de medio siglo en el Caribe colombiano."),
                new Libro("Ficciones", "978-8420633121", 1944, GeneroLibro.FANTASIA, 2, borges,
                        "Colección de cuentos sobre laberintos, bibliotecas infinitas, espejos y paradojas del tiempo."),
                new Libro("El Aleph", "978-8420633138", 1949, GeneroLibro.FANTASIA, 0, borges,
                        "Relatos fantásticos que exploran la memoria, la identidad y el punto donde convergen todos los lugares."),
                new Libro("La casa de los espíritus", "978-1501117015", 1982, GeneroLibro.NOVELA, 4, allende,
                        "Saga familiar de los Trueba marcada por la memoria, la política y el realismo mágico."),
                new Libro("Fundación", "978-8497593793", 1951, GeneroLibro.CIENCIA_FICCION, 6, asimov,
                        "Hari Seldon utiliza la psicohistoria para preservar el saber humano ante la caída del Imperio Galáctico."),
                new Libro("Yo, robot", "978-8435021364", 1950, GeneroLibro.CIENCIA_FICCION, 1, asimov,
                        "Nueve relatos entrelazados sobre las Tres Leyes de la Robótica y la relación entre humanos y máquinas."),
                new Libro("Clean Code", "978-0132350884", 2008, GeneroLibro.TECNOLOGIA, 3, martin,
                        "Manual práctico de artesanía de software ágil con principios y patrones para escribir código legible."),
                new Libro("Clean Architecture", "978-0134494166", 2017, GeneroLibro.TECNOLOGIA, 2, martin,
                        "Guía sobre diseño de límites, independencia de frameworks y arquitectura sostenible en software."),
                new Libro("Veinte poemas de amor y una canción desesperada", "978-8437604640", 1924,
                        GeneroLibro.POESIA, 4, neruda,
                        "Poemario juvenil que combina intimidad amorosa, naturaleza y melancolía.")
        ));

        log.info("Catálogo inicial sembrado: {} autores y {} libros",
                autorRepository.count(), libroRepository.count());
    }

    private void sembrarPortadas() {
        List<Libro> libros = libroRepository.findAll();
        int cargadas = 0;
        for (Libro libro : libros) {
            String archivo = PORTADAS_SEMILLA.get(libro.getIsbn());
            if (archivo == null) {
                continue;
            }
            byte[] bytes = leerRecurso("seed-covers/" + archivo);
            if (bytes != null) {
                archivoRepository.save(new LibroArchivo(
                        libro, TipoArchivoLibro.PORTADA, archivo, "image/webp", bytes
                ));
                cargadas++;
            }
        }
        if (cargadas > 0) {
            log.info("Portadas WebP iniciales cargadas en base de datos: {}", cargadas);
        }
    }

    private void sembrarLecturas() {
        Map<String, String[]> guias = Map.of(
                "978-0307474728", new String[]{"guia-lectura-macondo.txt", """
                        GUÍA DE LECTURA — CIEN AÑOS DE SOLEDAD
                        Autor: Gabriel García Márquez (1967)

                        Temas principales para el lector:
                        1. El tiempo circular frente al tiempo histórico en Macondo.
                        2. La soledad como rasgo hereditario de la familia Buendía.
                        3. La fusión natural entre hechos cotidianos y lo maravilloso.
                        """},
                "978-8420633121", new String[]{"notas-ficciones.txt", """
                        NOTAS DE LECTURA — FICCIONES
                        Autor: Jorge Luis Borges (1944)

                        Relatos destacados:
                        - Tlön, Uqbar, Orbis Tertius: mundos construidos desde una enciclopedia.
                        - La biblioteca de Babel: el universo concebido como biblioteca total.
                        - El jardín de senderos que se bifurcan: laberinto temporal de decisiones.
                        """},
                "978-0132350884", new String[]{"resumen-clean-code.txt", """
                        RESUMEN PRÁCTICO — CLEAN CODE
                        Autor: Robert C. Martin (2008)

                        Reglas esenciales:
                        - Nombres con intención: el código se lee muchas más veces de las que se escribe.
                        - Funciones pequeñas con una sola responsabilidad y pocos argumentos.
                        - Manejo explícito de errores y pruebas automatizadas rápidas e independientes.
                        """}
        );

        for (Libro libro : libroRepository.findAll()) {
            String[] info = guias.get(libro.getIsbn());
            if (info != null) {
                archivoRepository.save(new LibroArchivo(
                        libro,
                        TipoArchivoLibro.LECTURA,
                        info[0],
                        "text/plain; charset=utf-8",
                        info[1].getBytes(StandardCharsets.UTF_8)
                ));
            }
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
            log.warn("No se pudo leer el recurso semilla {}: {}", path, ex.getMessage());
            return null;
        }
    }
}
