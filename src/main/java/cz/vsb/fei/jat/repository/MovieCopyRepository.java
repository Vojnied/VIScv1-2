package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.MovieCopy;

import java.util.List;
import java.util.Optional;

public interface MovieCopyRepository {

    Optional<MovieCopy> findById(int id);

    List<MovieCopy> findAll();

    MovieCopy insert(MovieCopy copy);

    List<MovieCopy> findByMovie(int movieId);

    //Copies in good condition that are not rented out
    List<MovieCopy> findAvailableByMovie(int movieId);

    boolean isAvailable(int copyId);

    void update(MovieCopy copy);
}
