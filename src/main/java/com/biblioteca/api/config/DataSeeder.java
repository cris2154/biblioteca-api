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
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Carga datos de ejemplo al iniciar la aplicación si la base de datos está vacía.
 * Se desactiva con app.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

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
        if (autorRepository.count() > 0) {
            return;
        }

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

        Libro cienAnios = new Libro("Cien años de soledad", "978-0307474728", 1967, GeneroLibro.NOVELA, 5, garcia,
                "Crónica de siete generaciones de la familia Buendía en el pueblo mítico de Macondo.");
        Libro amorColera = new Libro("El amor en los tiempos del cólera", "978-0307387264", 1985, GeneroLibro.NOVELA, 3, garcia,
                "Historia de un amor paciente que atraviesa más de medio siglo en el Caribe colombiano.");
        Libro ficciones = new Libro("Ficciones", "978-8420633121", 1944, GeneroLibro.FANTASIA, 2, borges,
                "Colección de cuentos sobre laberintos, bibliotecas infinitas, espejos y paradojas del tiempo.");
        Libro aleph = new Libro("El Aleph", "978-8420633138", 1949, GeneroLibro.FANTASIA, 0, borges,
                "Relatos fantásticos que exploran la memoria, la identidad y el punto donde convergen todos los lugares.");
        Libro casaEspiritus = new Libro("La casa de los espíritus", "978-1501117015", 1982, GeneroLibro.NOVELA, 4, allende,
                "Saga familiar de los Trueba marcada por la memoria, la política y el realismo mágico.");
        Libro fundacion = new Libro("Fundación", "978-8497593793", 1951, GeneroLibro.CIENCIA_FICCION, 6, asimov,
                "Hari Seldon utiliza la psicohistoria para preservar el saber humano ante la caída del Imperio Galáctico.");
        Libro yoRobot = new Libro("Yo, robot", "978-8435021364", 1950, GeneroLibro.CIENCIA_FICCION, 1, asimov,
                "Nueve relatos entrelazados sobre las Tres Leyes de la Robótica y la relación entre humanos y máquinas.");
        Libro cleanCode = new Libro("Clean Code", "978-0132350884", 2008, GeneroLibro.TECNOLOGIA, 3, martin,
                "Manual práctico de artesanía de software ágil con principios y patrones para escribir código legible.");
        Libro cleanArch = new Libro("Clean Architecture", "978-0134494166", 2017, GeneroLibro.TECNOLOGIA, 2, martin,
                "Guía sobre diseño de límites, independencia de frameworks y arquitectura sostenible en software.");
        Libro veintePoemas = new Libro("Veinte poemas de amor y una canción desesperada", "978-8437604640", 1924,
                GeneroLibro.POESIA, 4, neruda,
                "Poemario juvenil que combina intimidad amorosa, naturaleza y melancolía.");

        libroRepository.saveAll(List.of(
                cienAnios, amorColera, ficciones, aleph, casaEspiritus,
                fundacion, yoRobot, cleanCode, cleanArch, veintePoemas
        ));

        // Guías de lectura de muestra para probar lectura en línea y descarga desde el primer arranque
        archivoRepository.saveAll(List.of(
                crearTexto(cienAnios, "guia-lectura-macondo.txt", """
                        GUÍA DE LECTURA — CIEN AÑOS DE SOLEDAD
                        Autor: Gabriel García Márquez (1967)

                        Temas principales para el lector:
                        1. El tiempo circular frente al tiempo histórico en Macondo.
                        2. La soledad como rasgo hereditario de la familia Buendía.
                        3. La fusión natural entre hechos cotidianos y lo maravilloso.

                        Sugerencia de uso en el portal:
                        Puedes reemplazar este archivo por un PDF, texto o imagen desde "Editar libro".
                        """),
                crearTexto(ficciones, "notas-ficciones.txt", """
                        NOTAS DE LECTURA — FICCIONES
                        Autor: Jorge Luis Borges (1944)

                        Relatos destacados:
                        - Tlön, Uqbar, Orbis Tertius: mundos construidos desde una enciclopedia.
                        - La biblioteca de Babel: el universo concebido como biblioteca total.
                        - El jardín de senderos que se bifurcan: laberinto temporal de decisiones.
                        """),
                crearTexto(cleanCode, "resumen-clean-code.txt", """
                        RESUMEN PRÁCTICO — CLEAN CODE
                        Autor: Robert C. Martin (2008)

                        Reglas esenciales:
                        - Nombres con intención: el código se lee muchas más veces de las que se escribe.
                        - Funciones pequeñas con una sola responsabilidad y pocos argumentos.
                        - Manejo explícito de errores y pruebas automatizadas rápidas e independientes.
                        """)
        ));

        log.info("Datos de ejemplo cargados: {} autores y {} libros",
                autorRepository.count(), libroRepository.count());
    }

    private LibroArchivo crearTexto(Libro libro, String nombre, String contenido) {
        return new LibroArchivo(
                libro,
                TipoArchivoLibro.LECTURA,
                nombre,
                "text/plain; charset=utf-8",
                contenido.getBytes(StandardCharsets.UTF_8)
        );
    }
}
