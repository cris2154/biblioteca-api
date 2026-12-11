package com.biblioteca.api.config;

import com.biblioteca.api.model.Autor;
import com.biblioteca.api.model.GeneroLibro;
import com.biblioteca.api.model.Libro;
import com.biblioteca.api.repository.AutorRepository;
import com.biblioteca.api.repository.LibroRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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

    public DataSeeder(AutorRepository autorRepository, LibroRepository libroRepository) {
        this.autorRepository = autorRepository;
        this.libroRepository = libroRepository;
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

        libroRepository.saveAll(List.of(
                new Libro("Cien años de soledad", "978-0307474728", 1967, GeneroLibro.NOVELA, 5, garcia),
                new Libro("El amor en los tiempos del cólera", "978-0307387264", 1985, GeneroLibro.NOVELA, 3, garcia),
                new Libro("Ficciones", "978-8420633121", 1944, GeneroLibro.FANTASIA, 2, borges),
                new Libro("El Aleph", "978-8420633138", 1949, GeneroLibro.FANTASIA, 0, borges),
                new Libro("La casa de los espíritus", "978-1501117015", 1982, GeneroLibro.NOVELA, 4, allende),
                new Libro("Fundación", "978-8497593793", 1951, GeneroLibro.CIENCIA_FICCION, 6, asimov),
                new Libro("Yo, robot", "978-8435021364", 1950, GeneroLibro.CIENCIA_FICCION, 1, asimov),
                new Libro("Clean Code", "978-0132350884", 2008, GeneroLibro.TECNOLOGIA, 3, martin),
                new Libro("Clean Architecture", "978-0134494166", 2017, GeneroLibro.TECNOLOGIA, 2, martin),
                new Libro("Veinte poemas de amor y una canción desesperada", "978-8437604640", 1924,
                        GeneroLibro.POESIA, 4, neruda)
        ));

        log.info("Datos de ejemplo cargados: {} autores y {} libros",
                autorRepository.count(), libroRepository.count());
    }
}
