package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;

import java.util.List;
import java.util.Optional;

public interface MovieRepository {

    Optional<Movie> findById(int id);

    List<Movie> findAll();

    /**
     * Inserts exactly one movie row.
     */
    Movie insert(Movie movie);

    Optional<MovieDetail> findDetail(int id);

    /**
     * Adds exactly one movie-actor link row.
     */
    void addActor(int movieId, int actorId);

    /**
     * Adds exactly one movie-genre link row.
     */
    void addGenre(int movieId, int genreId);

    /** Rewrites title, year and length of an existing movie. */
    void update(Movie movie);

    /** Deletes the movie row; its cast/genre links must be removed first. */
    void delete(int movieId);

    /** Removes every movie-actor link row of the movie. */
    void removeActors(int movieId);

    /** Removes every movie-genre link row of the movie. */
    void removeGenres(int movieId);
}
