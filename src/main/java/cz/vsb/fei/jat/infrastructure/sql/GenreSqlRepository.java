package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.GenreMapper;
import cz.vsb.fei.jat.repository.GenreRepository;

import java.util.List;
import java.util.Optional;

public class GenreSqlRepository implements GenreRepository {

    private static final String SELECT =
            "SELECT genre_id AS g_id, name AS g_name FROM dbo.Genre";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public GenreSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Genre> findById(int id) {
        Genre known = identityMap.get(Genre.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE genre_id = ?", new Object[]{id},
                        rs -> GenreMapper.map(rs, "g_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<Genre> findAll() {
        return jdbc.query(SELECT + " ORDER BY genre_id", new Object[0],
                rs -> GenreMapper.map(rs, "g_", identityMap));
    }

    @Override
    public Genre insert(Genre genre) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Genre (name) VALUES (?)",
                new Object[]{genre.name()});
        return identityMap.register(Genre.class, id, genre.withId(id));
    }
}
