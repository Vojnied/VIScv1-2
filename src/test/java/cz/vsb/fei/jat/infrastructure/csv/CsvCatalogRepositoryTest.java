package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvCatalogRepositoryTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @Test
    void readsAllMovies() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Movie> movies = unit.movies().findAll();

            assertEquals(5, movies.size());
            assertEquals(new Movie(1, "The Matrix", 1999, 136), movies.get(0));
            unit.commit();
        }
    }

    @Test
    void movieDetailContainsCastAndGenres() {
        try (UnitOfWork unit = factory.createUnit()) {
            MovieDetail detail = unit.movies().findDetail(1).orElseThrow();

            assertEquals(2, detail.actors().size());
            assertEquals(2, detail.genres().size());
            assertEquals("Keanu", detail.actors().get(0).firstName());
            assertEquals("Action", detail.genres().get(0).name());
            unit.commit();
        }
    }

    @Test
    void findsCopiesAndAvailability() {
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(3, unit.copies().findByMovie(1).size());
            assertEquals(1, unit.copies().findAvailableByMovie(1).size());
            assertEquals(2, unit.copies().findAvailableByMovie(1).get(0).id());

            assertFalse(unit.copies().isAvailable(1));
            assertTrue(unit.copies().isAvailable(2));
            assertFalse(unit.copies().isAvailable(3));
            assertTrue(unit.copies().isAvailable(4));
            assertFalse(unit.copies().isAvailable(6));
            unit.commit();
        }
    }

    @Test
    void insertsMovieWithCastAndGenres() {
        MovieDetail reloaded;
        try (UnitOfWork unit = factory.createUnit()) {
            Movie saved = unit.movies().insert(new Movie(0, "Test Movie", 2020, 100));
            for (int actorId : List.of(1, 2)) {
                unit.movies().addActor(saved.id(), actorId);
            }
            for (int genreId : List.of(2, 6)) {
                unit.movies().addGenre(saved.id(), genreId);
            }
            unit.commit();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            reloaded = unit.movies().findDetail(6).orElseThrow();
        }

        assertEquals("Test Movie", reloaded.movie().title());
        assertEquals(2, reloaded.actors().size());
        assertEquals(2, reloaded.genres().size());
    }

    @Test
    void insertsCustomerWithNextId() {
        Customer saved;
        try (UnitOfWork unit = factory.createUnit()) {
            saved = unit.customers().insert(new Customer(0, "New", "Customer", "+420123456789"));
            unit.commit();
        }

        assertEquals(5, saved.id());
        try (UnitOfWork unit = factory.createUnit()) {
            assertEquals(saved, unit.customers().findById(5).orElseThrow());
            assertEquals(5, unit.customers().findAll().size());
        }
    }

    @Test
    void roundTripsValueWithSemicolon() {
        try (UnitOfWork unit = factory.createUnit()) {
            Customer saved = unit.customers().insert(new Customer(0, "Odd", "Value", "a;b\"c"));
            unit.commit();

            assertEquals("a;b\"c", unit.customers().findById(saved.id()).orElseThrow().phone());
        }
    }

    @Test
    void missingFileFailsWithDataAccessException() throws IOException {
        java.nio.file.Files.delete(tempDir.resolve("Movie.csv"));

        assertThrows(cz.vsb.fei.jat.domain.DataAccessException.class, () -> {
            try (UnitOfWork unit = factory.createUnit()) {
                unit.movies().findAll();
            }
        });
    }
}
