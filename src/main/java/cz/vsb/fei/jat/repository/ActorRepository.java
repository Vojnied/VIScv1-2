package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Actor;

import java.util.List;
import java.util.Optional;

public interface ActorRepository {

    Optional<Actor> findById(int id);

    List<Actor> findAll();

    Actor insert(Actor actor);
}
