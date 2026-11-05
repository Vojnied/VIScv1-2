package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.BusinessRuleException;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.MovieRepository;

import java.util.List;

public class CatalogService {

    private static final int MIN_RELEASE_YEAR = 1888;
    private static final int MAX_RELEASE_YEAR = 2100;

    private final MovieRepository movies;
    private final MovieCopyRepository copies;

    public CatalogService(MovieRepository movies, MovieCopyRepository copies) {
        this.movies = movies;
        this.copies = copies;
    }

    public List<Movie> listMovies() {
        return movies.findAll();
    }

    public MovieDetail getMovieDetail(int movieId) {
        return movies.findDetail(movieId)
                .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
    }

    public List<MovieCopy> listCopies(int movieId) {
        requireMovie(movieId);
        return copies.findByMovie(movieId);
    }

    public List<MovieCopy> listAvailableCopies(int movieId) {
        requireMovie(movieId);
        return copies.findAvailableByMovie(movieId);
    }

    public boolean isCopyAvailable(int copyId) {
        return copies.isAvailable(copyId);
    }

    /**
     * Inserts the movie together with its cast and genres.
     */
    public MovieDetail addMovie(Movie movie, List<Integer> actorIds, List<Integer> genreIds) {
        validate(movie);
        return movies.insert(movie, actorIds, genreIds);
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
        movies.findById(movieId)
                .orElseThrow(() -> new NotFoundException("Movie " + movieId + " does not exist"));
    }
}
