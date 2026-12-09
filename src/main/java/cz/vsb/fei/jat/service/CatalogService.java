package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.CopyStatus;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.MovieSummary;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.BusinessRuleException;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

//Movies, copies, actors and genres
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

    //All movies with genres, cast and copy availability
    public List<MovieSummary> listCatalog() {
        try (UnitOfWork unit = factory.createUnit()) {
            List<MovieSummary> summaries = new ArrayList<>();
            for (Movie movie : unit.movies().findAll()) {
                summaries.add(buildSummary(unit, movie));
            }
            unit.commit();
            return summaries;
        }
    }

    public MovieSummary getMovieSummary(int movieId) {
        try (UnitOfWork unit = factory.createUnit()) {
            Movie movie = unit.movies().findById(movieId)
                    .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
            MovieSummary summary = buildSummary(unit, movie);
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

    private static MovieSummary buildSummary(UnitOfWork unit, Movie movie) {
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

    public MovieDetail addMovie(User actor, Movie movie, List<Integer> actorIds,
                                List<Integer> genreIds) {
        Authorization.requireAdmin(actor, "add movies");
        validateMovie(movie);
        Movie saved;
        try (UnitOfWork unit = factory.createUnit()) {
            requireActorsAndGenres(unit, actorIds, genreIds);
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

    public MovieDetail updateMovie(User actor, Movie movie, List<Integer> actorIds,
                                   List<Integer> genreIds) {
        Authorization.requireAdmin(actor, "edit movies");
        validateMovie(movie);
        try (UnitOfWork unit = factory.createUnit()) {
            if (unit.movies().findById(movie.id()).isEmpty()) {
                throw new NotFoundException("Movie " + movie.id() + " does not exist");
            }
            requireActorsAndGenres(unit, actorIds, genreIds);
            unit.movies().update(movie);
            unit.movies().removeActors(movie.id());
            unit.movies().removeGenres(movie.id());
            for (Integer actorId : distinct(actorIds)) {
                unit.movies().addActor(movie.id(), actorId);
            }
            for (Integer genreId : distinct(genreIds)) {
                unit.movies().addGenre(movie.id(), genreId);
            }
            unit.commit();
        }
        return getMovieDetail(movie.id());
    }

    //Deletes a movie that has no copies
    public void deleteMovie(User actor, int movieId) {
        Authorization.requireAdmin(actor, "delete movies");
        try (UnitOfWork unit = factory.createUnit()) {
            Movie movie = unit.movies().findById(movieId)
                    .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
            if (!unit.copies().findByMovie(movieId).isEmpty()) {
                throw new BusinessRuleException("\"" + movie.title() + "\" has copies; "
                        + "retire the copies instead of deleting the movie");
            }
            unit.movies().removeActors(movieId);
            unit.movies().removeGenres(movieId);
            unit.movies().delete(movieId);
            unit.commit();
        }
    }

    public MovieCopy addCopy(User actor, int movieId, int branchId, Format format) {
        Authorization.requireAdmin(actor, "add copies");
        if (format == null) {
            throw new BusinessRuleException("Choose the format of the copy");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Movie movie = unit.movies().findById(movieId)
                    .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
            RentalBranch branch = requireBranch(unit, branchId);
            MovieCopy saved = unit.copies().insert(
                    new MovieCopy(0, movie, branch, format, CopyCondition.GOOD));
            unit.commit();
            return saved;
        }
    }

    //Moves a copy to another branch or changes its condition
    public MovieCopy updateCopy(User actor, int copyId, int branchId, CopyCondition condition) {
        Authorization.requireAdmin(actor, "edit copies");
        if (condition == null) {
            throw new BusinessRuleException("Choose the condition of the copy");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            MovieCopy copy = unit.copies().findById(copyId)
                    .orElseThrow(() -> new NotFoundException("Copy " + copyId + " does not exist"));
            RentalBranch branch = requireBranch(unit, branchId);
            boolean changed = branch.id() != copy.branch().id() || condition != copy.condition();
            if (changed && isRentedOut(unit, copy)) {
                throw new BusinessRuleException("Copy " + copyId
                        + " is rented out; it can be changed after it is returned");
            }
            MovieCopy updated = new MovieCopy(copy.id(), copy.movie(), branch, copy.format(), condition);
            if (changed) {
                unit.copies().update(updated);
            }
            unit.commit();
            return updated;
        }
    }

    public Actor addActor(User actor, String firstName, String lastName) {
        Authorization.requireAdmin(actor, "add actors");
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new BusinessRuleException("Enter the first and the last name of the actor");
        }
        try (UnitOfWork unit = factory.createUnit()) {
            Actor saved = unit.actors().insert(new Actor(0, firstName.trim(), lastName.trim()));
            unit.commit();
            return saved;
        }
    }

    public Genre addGenre(User actor, String name) {
        Authorization.requireAdmin(actor, "add genres");
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Genre name must not be blank");
        }
        String genreName = name.trim();
        try (UnitOfWork unit = factory.createUnit()) {
            boolean exists = unit.genres().findAll().stream()
                    .anyMatch(genre -> genre.name().toLowerCase(Locale.ROOT)
                            .equals(genreName.toLowerCase(Locale.ROOT)));
            if (exists) {
                throw new BusinessRuleException("Genre \"" + genreName + "\" already exists");
            }
            Genre saved = unit.genres().insert(new Genre(0, genreName));
            unit.commit();
            return saved;
        }
    }

    private static boolean isRentedOut(UnitOfWork unit, MovieCopy copy) {
        return copy.condition() == CopyCondition.GOOD && !unit.copies().isAvailable(copy.id());
    }

    private static RentalBranch requireBranch(UnitOfWork unit, int branchId) {
        return unit.branches().findById(branchId)
                .orElseThrow(() -> new NotFoundException("Branch " + branchId + " does not exist"));
    }

    private static void requireActorsAndGenres(UnitOfWork unit, List<Integer> actorIds,
                                               List<Integer> genreIds) {
        for (Integer actorId : actorIds) {
            unit.actors().findById(actorId)
                    .orElseThrow(() -> new NotFoundException("Actor " + actorId + " does not exist"));
        }
        for (Integer genreId : genreIds) {
            unit.genres().findById(genreId)
                    .orElseThrow(() -> new NotFoundException("Genre " + genreId + " does not exist"));
        }
    }

    private static List<Integer> distinct(List<Integer> ids) {
        return ids.stream().distinct().toList();
    }

    private void validateMovie(Movie movie) {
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
