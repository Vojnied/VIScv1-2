package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.ActorMapper;
import cz.vsb.fei.jat.repository.ActorRepository;

import java.util.List;
import java.util.Optional;

public class ActorSqlRepository implements ActorRepository {

    private static final String SELECT =
            "SELECT actor_id AS a_id, first_name AS a_first_name, last_name AS a_last_name FROM dbo.Actor";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public ActorSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Actor> findById(int id) {
        Actor known = identityMap.get(Actor.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE actor_id = ?", new Object[]{id},
                        rs -> ActorMapper.map(rs, "a_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<Actor> findAll() {
        return jdbc.query(SELECT + " ORDER BY actor_id", new Object[0],
                rs -> ActorMapper.map(rs, "a_", identityMap));
    }

    @Override
    public Actor insert(Actor actor) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Actor (first_name, last_name) VALUES (?, ?)",
                new Object[]{actor.firstName(), actor.lastName()});
        return identityMap.register(Actor.class, id, actor.withId(id));
    }
}
