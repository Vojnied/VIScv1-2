package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;
import cz.vsb.fei.jat.support.CsvFixture;
import cz.vsb.fei.jat.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogServiceTest {

    @TempDir
    Path tempDir;

    private UnitOfWorkFactory factory;
    private CatalogService service;

    @BeforeEach
    void setUp() throws IOException {
        factory = CsvFixture.create(tempDir);
        service = new CatalogService(factory);
    }

    @Test
    void listsMoviesAndDetail() {
        assertEquals(5, service.listMovies().size());
        MovieDetail detail = service.getMovieDetail(1);
        assertEquals(2, detail.actors().size());
        assertEquals(2, detail.genres().size());
    }

    @Test
    void listsCopiesAndAvailability() {
        assertEquals(3, service.listCopies(1).size());
        assertEquals(1, service.listAvailableCopies(1).size());
        assertTrue(service.isCopyAvailable(2));
    }

    @Test
    void unknownMovieThrows() {
        assertThrows(NotFoundException.class, () -> service.getMovieDetail(999));
        assertThrows(NotFoundException.class, () -> service.listCopies(999));
    }

    @Test
    void addsMovieWithCastAndGenres() {
        MovieDetail detail = service.addMovie(TestUsers.ADMIN,
                new Movie(0, "Test Movie", 2020, 100),
                List.of(1, 2), List.of(2, 6));

        assertEquals(6, detail.movie().id());
        assertEquals(2, detail.actors().size());
        assertEquals(2, detail.genres().size());
    }

    @Test
    void rejectsInvalidMovieValues() {
        assertThrows(BusinessRuleException.class, () -> service.addMovie(TestUsers.ADMIN,
                new Movie(0, " ", 2020, 100), List.of(), List.of()));
        assertThrows(BusinessRuleException.class, () -> service.addMovie(TestUsers.ADMIN,
                new Movie(0, "Bad", 1800, 100), List.of(), List.of()));
        assertThrows(BusinessRuleException.class, () -> service.addMovie(TestUsers.ADMIN,
                new Movie(0, "Bad", 2020, 0), List.of(), List.of()));
    }

    @Test
    void rejectsUnknownActor() {
        assertThrows(NotFoundException.class, () -> service.addMovie(TestUsers.ADMIN,
                new Movie(0, "Bad cast", 2020, 100), List.of(999), List.of()));
    }

    @Test
    void rejectsAddMovieForUserRole() {
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.addMovie(TestUsers.user(1),
                        new Movie(0, "Nope", 2020, 100), List.of(), List.of()));
    }

    @Test
    void catalogCombinesCastGenresAndCopyAvailability() {
        List<MovieSummary> catalog = service.listCatalog();

        assertEquals(5, catalog.size());
        MovieSummary matrix = catalog.stream()
                .filter(s -> s.movie().id() == 1).findFirst().orElseThrow();
        assertEquals(2, matrix.actors().size());
        assertEquals(2, matrix.genres().size());
        assertEquals(3, matrix.copies().size());
        assertEquals(1, matrix.availableCount());
        assertEquals(2, matrix.availableCopies().get(0).copy().id());
        assertEquals("Rented", matrix.copies().get(0).label());
        assertEquals("Damaged", matrix.copies().get(2).label());
        assertEquals(1, service.getMovieSummary(1).availableCount());
        assertThrows(NotFoundException.class, () -> service.getMovieSummary(99));
    }

    @Test
    void listsActorsAndGenresSorted() {
        assertEquals(10, service.listActors().size());
        List<String> genres = service.listGenres().stream().map(g -> g.name()).toList();
        assertEquals(List.of("Action", "Comedy", "Crime", "Drama", "Sci-Fi", "Thriller"), genres);
    }
}
