package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;

import java.util.List;
import java.util.Optional;

public interface MovieRepository {

    Optional<Movie> findById(int id);

    List<Movie> findAll();

    Movie insert(Movie movie);

    Optional<MovieDetail> findDetail(int id);

    /**
     * Inserts the movie and its cast/genre junction rows, then returns the
     * linked read model for the new movie.
     */
    MovieDetail insert(Movie movie, List<Integer> actorIds, List<Integer> genreIds);
}
