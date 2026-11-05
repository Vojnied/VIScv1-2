package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.repository.ActorRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ActorCsvRepository implements ActorRepository {

    private static final String TABLE = "Actor";

    private final CsvLoader loader;

    public ActorCsvRepository(CsvLoader loader) {
        this.loader = loader;
    }

    @Override
    public Optional<Actor> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "actor_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Actor> findAll() {
        List<Actor> actors = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            actors.add(map(row));
        }
        return actors;
    }

    @Override
    public Actor insert(Actor actor) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("actor_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("actor_id", String.valueOf(id));
        row.put("first_name", actor.firstName());
        row.put("last_name", actor.lastName());
        table.append(row);
        return actor.withId(id);
    }

    private Actor map(Map<String, String> row) {
        return new Actor(
                CsvLoader.integer(row, "actor_id"),
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name"));
    }
}
