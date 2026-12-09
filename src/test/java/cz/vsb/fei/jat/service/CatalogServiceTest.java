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

    @Test
    void addsMovesRepairsAndRetiresCopies() {
        cz.vsb.fei.jat.domain.MovieCopy added = service.addCopy(TestUsers.ADMIN, 5, 1,
                cz.vsb.fei.jat.domain.Format.BLU_RAY);
        assertEquals(10, added.id());
        assertTrue(service.isCopyAvailable(10));

        // copy 3 is damaged: repair it and move it to Ostrava
        service.updateCopy(TestUsers.ADMIN, 3, 1, cz.vsb.fei.jat.domain.CopyCondition.GOOD);
        assertTrue(service.isCopyAvailable(3));
        assertEquals("Ostrava", service.getMovieSummary(1).copies().get(2).copy().branch().name());

        // copy 1 is rented out and cannot be changed until it is returned
        assertThrows(BusinessRuleException.class, () -> service.updateCopy(TestUsers.ADMIN, 1, 2,
                cz.vsb.fei.jat.domain.CopyCondition.GOOD));
        assertThrows(BusinessRuleException.class, () -> service.updateCopy(TestUsers.ADMIN, 1, 1,
                cz.vsb.fei.jat.domain.CopyCondition.RETIRED));

        service.updateCopy(TestUsers.ADMIN, 2, 1, cz.vsb.fei.jat.domain.CopyCondition.RETIRED);
        assertEquals(1, service.listAvailableCopies(1).size()); // copy 3 only

        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.addCopy(TestUsers.user(1), 5, 1, cz.vsb.fei.jat.domain.Format.DVD));
        assertThrows(NotFoundException.class,
                () -> service.addCopy(TestUsers.ADMIN, 5, 9, cz.vsb.fei.jat.domain.Format.DVD));
    }

    @Test
    void editsMovieAndReplacesCastAndGenres() {
        MovieDetail detail = service.updateMovie(TestUsers.ADMIN,
                new Movie(1, "The Matrix (1999)", 1999, 136), List.of(3), List.of(2, 6));

        assertEquals("The Matrix (1999)", detail.movie().title());
        assertEquals(List.of(3), detail.actors().stream().map(a -> a.id()).toList());
        assertEquals(List.of(2, 6), detail.genres().stream().map(g -> g.id()).sorted().toList());
        assertThrows(BusinessRuleException.class, () -> service.updateMovie(TestUsers.ADMIN,
                new Movie(1, " ", null, null), List.of(), List.of()));
    }

    @Test
    void deletesOnlyMoviesWithoutCopies() {
        assertThrows(BusinessRuleException.class, () -> service.deleteMovie(TestUsers.ADMIN, 1));

        MovieDetail added = service.addMovie(TestUsers.ADMIN, new Movie(0, "Tenet", 2020, 150),
                List.of(1), List.of(2));
        service.deleteMovie(TestUsers.ADMIN, added.movie().id());

        assertEquals(5, service.listMovies().size());
        assertThrows(NotFoundException.class, () -> service.getMovieDetail(added.movie().id()));
    }

    @Test
    void addsActorsAndUniqueGenres() {
        assertEquals(11, service.addActor(TestUsers.ADMIN, "Zendaya", "Coleman").id());
        assertEquals(7, service.addGenre(TestUsers.ADMIN, "Animation").id());
        assertThrows(BusinessRuleException.class, () -> service.addGenre(TestUsers.ADMIN, "drama"));
        assertThrows(BusinessRuleException.class, () -> service.addActor(TestUsers.ADMIN, "", "X"));
        assertThrows(cz.vsb.fei.jat.domain.AccessDeniedException.class,
                () -> service.addGenre(TestUsers.user(1), "Western"));
    }
}
