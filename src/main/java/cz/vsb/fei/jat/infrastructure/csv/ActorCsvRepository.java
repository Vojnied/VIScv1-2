package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.ActorRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ActorCsvRepository implements ActorRepository {

    private static final String TABLE = "Actor";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public ActorCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Actor> findById(int id) {
        Actor known = identityMap.get(Actor.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "actor_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Actor> findAll() {
        List<Actor> actors = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            actors.add(map(row));
        }
        return actors;
    }

    @Override
    public Actor insert(Actor actor) {
        int id = unit.nextId(TABLE, "actor_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("actor_id", String.valueOf(id));
        row.put("first_name", actor.firstName());
        row.put("last_name", actor.lastName());
        unit.stageAppend(TABLE, row);
        return identityMap.register(Actor.class, id, actor.withId(id));
    }

    private Actor map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "actor_id");
        Actor known = identityMap.get(Actor.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Actor.class, id, new Actor(
                id,
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name")));
    }
}
