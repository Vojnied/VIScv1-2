package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.GenreRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GenreCsvRepository implements GenreRepository {

    private static final String TABLE = "Genre";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public GenreCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Genre> findById(int id) {
        Genre known = identityMap.get(Genre.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "genre_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Genre> findAll() {
        List<Genre> genres = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            genres.add(map(row));
        }
        return genres;
    }

    @Override
    public Genre insert(Genre genre) {
        int id = unit.nextId(TABLE, "genre_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("genre_id", String.valueOf(id));
        row.put("name", genre.name());
        unit.stageAppend(TABLE, row);
        return identityMap.register(Genre.class, id, genre.withId(id));
    }

    private Genre map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "genre_id");
        Genre known = identityMap.get(Genre.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Genre.class, id,
                new Genre(id, CsvLoader.required(row, "name")));
    }
}
