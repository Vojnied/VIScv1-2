package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.repository.RepositoryFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvCatalogRepositoryTest {

    @TempDir
    Path tempDir;

    private RepositoryFactory factory;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
    }

    @AfterEach
    void tearDown() {
        factory.close();
    }

    @Test
    void readsAllMovies() {
        List<Movie> movies = factory.movies().findAll();

        assertEquals(5, movies.size());
        assertEquals(new Movie(1, "The Matrix", 1999, 136), movies.get(0));
    }

    @Test
    void movieDetailContainsCastAndGenres() {
        MovieDetail detail = factory.movies().findDetail(1).orElseThrow();

        assertEquals(2, detail.actors().size());
        assertEquals(2, detail.genres().size());
        assertEquals("Keanu", detail.actors().get(0).firstName());
        assertEquals("Action", detail.genres().get(0).name());
    }

    @Test
    void findsCopiesAndAvailability() {
        assertEquals(3, factory.copies().findByMovie(1).size());
        assertEquals(1, factory.copies().findAvailableByMovie(1).size());
        assertEquals(2, factory.copies().findAvailableByMovie(1).get(0).id());

        assertFalse(factory.copies().isAvailable(1));
        assertTrue(factory.copies().isAvailable(2));
        assertFalse(factory.copies().isAvailable(3));
        assertTrue(factory.copies().isAvailable(4));
        assertFalse(factory.copies().isAvailable(6));
    }

    @Test
    void insertsMovieWithCastAndGenres() {
        MovieDetail detail = factory.movies().insert(
                new Movie(0, "Test Movie", 2020, 100),
                List.of(1, 2), List.of(2, 6));

        assertEquals(6, detail.movie().id());
        assertEquals(2, detail.actors().size());
        assertEquals(2, detail.genres().size());

        MovieDetail reloaded = factory.movies().findDetail(6).orElseThrow();
        assertEquals("Test Movie", reloaded.movie().title());
        assertEquals(2, reloaded.actors().size());
        assertEquals(2, reloaded.genres().size());
    }

    @Test
    void insertsCustomerWithNextId() {
        Customer saved = factory.customers().insert(
                new Customer(0, "New", "Customer", "+420123456789"));

        assertEquals(5, saved.id());
        assertEquals(saved, factory.customers().findById(5).orElseThrow());
        assertEquals(5, factory.customers().findAll().size());
    }

    @Test
    void roundTripsValueWithSemicolon() {
        Customer saved = factory.customers().insert(
                new Customer(0, "Odd", "Value", "a;b\"c"));

        assertEquals("a;b\"c", factory.customers().findById(saved.id()).orElseThrow().phone());
    }

    @Test
    void missingFileFailsWithDataAccessException() throws IOException {
        java.nio.file.Files.delete(tempDir.resolve("Movie.csv"));

        org.junit.jupiter.api.Assertions.assertThrows(
                cz.vsb.fei.jat.domain.DataAccessException.class,
                () -> factory.movies().findAll());
    }
}
