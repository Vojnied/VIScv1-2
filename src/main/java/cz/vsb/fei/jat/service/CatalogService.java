package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.List;

public class CatalogService {

    private static final int MIN_RELEASE_YEAR = 1888;
    private static final int MAX_RELEASE_YEAR = 2100;

    private final UnitOfWorkFactory factory;

    public CatalogService(UnitOfWorkFactory factory) {
        this.factory = factory;
    }

    public List<Movie> listMovies() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Movie> movies = unit.movies().findAll();
            unit.commit();
            return movies;
        }
    }

    public MovieDetail getMovieDetail(int movieId) {
        try (UnitOfWork unit = factory.createUnit()) {
            MovieDetail detail = unit.movies().findDetail(movieId)
                    .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
            unit.commit();
            return detail;
        }
    }

    public List<MovieCopy> listCopies(int movieId) {
        requireMovie(movieId);
        try (UnitOfWork unit = factory.createUnit()) {
            List<MovieCopy> copies = unit.copies().findByMovie(movieId);
            unit.commit();
            return copies;
        }
    }

    public List<MovieCopy> listAvailableCopies(int movieId) {
        requireMovie(movieId);
        try (UnitOfWork unit = factory.createUnit()) {
            List<MovieCopy> copies = unit.copies().findAvailableByMovie(movieId);
            unit.commit();
            return copies;
        }
    }

    public boolean isCopyAvailable(int copyId) {
        try (UnitOfWork unit = factory.createUnit()) {
            boolean available = unit.copies().isAvailable(copyId);
            unit.commit();
            return available;
        }
    }

    /**
     * Inserts the movie together with its cast and genre link rows, one row at
     * a time, inside one unit of work; the aggregate read model is loaded in a
     * second unit afterwards so both backends see committed data.
     */
    public MovieDetail addMovie(User actor, Movie movie, List<Integer> actorIds,
                                List<Integer> genreIds) {
        Authorization.requireAdmin(actor, "add movies");
        validate(movie);
        Movie saved;
        try (UnitOfWork unit = factory.createUnit()) {
            for (Integer actorId : actorIds) {
                unit.actors().findById(actorId)
                        .orElseThrow(() -> new NotFoundException(
                                "Actor " + actorId + " does not exist"));
            }
            for (Integer genreId : genreIds) {
                unit.genres().findById(genreId)
                        .orElseThrow(() -> new NotFoundException(
                                "Genre " + genreId + " does not exist"));
            }
            saved = unit.movies().insert(movie);
            for (Integer actorId : actorIds) {
                unit.movies().addActor(saved.id(), actorId);
            }
            for (Integer genreId : genreIds) {
                unit.movies().addGenre(saved.id(), genreId);
            }
            unit.commit();
        }
        try (UnitOfWork unit = factory.createUnit()) {
            return unit.movies().findDetail(saved.id())
                    .orElseThrow(() -> new NotFoundException(
                            "Movie " + saved.id() + " does not exist"));
        }
    }

    private void validate(Movie movie) {
        if (movie.title() == null || movie.title().isBlank()) {
            throw new BusinessRuleException("Movie title must not be blank");
        }
        if (movie.releaseYear() != null
                && (movie.releaseYear() < MIN_RELEASE_YEAR || movie.releaseYear() > MAX_RELEASE_YEAR)) {
            throw new BusinessRuleException(
                    "Release year must be between " + MIN_RELEASE_YEAR + " and " + MAX_RELEASE_YEAR);
        }
        if (movie.durationMinutes() != null && movie.durationMinutes() <= 0) {
            throw new BusinessRuleException("Duration must be a positive number of minutes");
        }
    }

    private void requireMovie(int movieId) {
        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.movies().findById(movieId).isEmpty()) {
                throw new NotFoundException("Movie " + movieId + " does not exist");
            }
            unit.commit();
        }
    }
}
