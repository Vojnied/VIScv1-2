package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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

    /**
     * The whole catalog with genres, cast and copy availability, read in one
     * unit of work so the UI does not issue one query per copy.
     */
    public List<MovieSummary> listCatalog() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<MovieSummary> summaries = new ArrayList<>();
            for (Movie movie : unit.movies().findAll()) {
                summaries.add(summarize(unit, movie));
            }
            unit.commit();
            return summaries;
        }
    }

    public MovieSummary getMovieSummary(int movieId) {
        try (UnitOfWork unit = factory.createUnit()) {
            Movie movie = unit.movies().findById(movieId)
                    .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
            MovieSummary summary = summarize(unit, movie);
            unit.commit();
            return summary;
        }
    }

    public List<Actor> listActors() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Actor> actors = new ArrayList<>(unit.actors().findAll());
            actors.sort(Comparator.comparing(Actor::lastName).thenComparing(Actor::firstName));
            unit.commit();
            return actors;
        }
    }

    public List<Genre> listGenres() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<Genre> genres = new ArrayList<>(unit.genres().findAll());
            genres.sort(Comparator.comparing(Genre::name));
            unit.commit();
            return genres;
        }
    }

    private static MovieSummary summarize(UnitOfWork unit, Movie movie) {
        MovieDetail detail = unit.movies().findDetail(movie.id())
                .orElse(new MovieDetail(movie, List.of(), List.of()));
        Set<Integer> availableIds = unit.copies().findAvailableByMovie(movie.id()).stream()
                .map(MovieCopy::id)
                .collect(Collectors.toSet());
        List<CopyStatus> copies = unit.copies().findByMovie(movie.id()).stream()
                .map(copy -> new CopyStatus(copy, availableIds.contains(copy.id())))
                .toList();
        return new MovieSummary(movie, detail.genres(), detail.actors(), copies);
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
