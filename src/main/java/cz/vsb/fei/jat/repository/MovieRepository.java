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

    void addActor(int movieId, int actorId);

    void addGenre(int movieId, int genreId);

    void update(Movie movie);

    void delete(int movieId);

    void removeActors(int movieId);

    void removeGenres(int movieId);
}
