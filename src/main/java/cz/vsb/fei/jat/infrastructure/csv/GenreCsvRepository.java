package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.repository.GenreRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GenreCsvRepository implements GenreRepository {

    private static final String TABLE = "Genre";

    private final CsvLoader loader;

    public GenreCsvRepository(CsvLoader loader) {
        this.loader = loader;
    }

    @Override
    public Optional<Genre> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "genre_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Genre> findAll() {
        List<Genre> genres = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            genres.add(map(row));
        }
        return genres;
    }

    @Override
    public Genre insert(Genre genre) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("genre_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("genre_id", String.valueOf(id));
        row.put("name", genre.name());
        table.append(row);
        return genre.withId(id);
    }

    private Genre map(Map<String, String> row) {
        return new Genre(
                CsvLoader.integer(row, "genre_id"),
                CsvLoader.required(row, "name"));
    }
}
