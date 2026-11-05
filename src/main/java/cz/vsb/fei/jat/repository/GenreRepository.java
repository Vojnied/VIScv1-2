package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Genre;

import java.util.List;
import java.util.Optional;

public interface GenreRepository {

    Optional<Genre> findById(int id);

    List<Genre> findAll();

    Genre insert(Genre genre);
}
