package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.infrastructure.sql.mapper.ActorMapper;
import cz.vsb.fei.jat.infrastructure.sql.mapper.GenreMapper;
import cz.vsb.fei.jat.infrastructure.sql.mapper.MovieMapper;
import cz.vsb.fei.jat.repository.ActorRepository;
import cz.vsb.fei.jat.repository.GenreRepository;
import cz.vsb.fei.jat.repository.MovieRepository;
import cz.vsb.fei.jat.repository.TransactionManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MovieSqlRepository implements MovieRepository {

    private static final String SELECT =
            "SELECT m.movie_id AS m_id, m.title AS m_title, "
                    + "m.release_year AS m_release_year, m.duration_minutes AS m_duration_minutes "
                    + "FROM dbo.Movie m";

    /**
     * Joining the cast and the genres in one statement produces a cartesian
     * product (actors x genres), so both lists are de-duplicated by id.
     */
    private static final String DETAIL_SELECT =
            "SELECT m.movie_id AS m_id, m.title AS m_title, "
                    + "m.release_year AS m_release_year, m.duration_minutes AS m_duration_minutes, "
                    + "a.actor_id AS a_id, a.first_name AS a_first_name, a.last_name AS a_last_name, "
                    + "g.genre_id AS g_id, g.name AS g_name "
                    + "FROM dbo.Movie m "
                    + "LEFT JOIN dbo.MovieActor ma ON ma.movie_id = m.movie_id "
                    + "LEFT JOIN dbo.Actor a ON a.actor_id = ma.actor_id "
                    + "LEFT JOIN dbo.MovieGenre mg ON mg.movie_id = m.movie_id "
                    + "LEFT JOIN dbo.Genre g ON g.genre_id = mg.genre_id "
                    + "WHERE m.movie_id = ? "
                    + "ORDER BY a.actor_id, g.genre_id";

    private final Jdbc jdbc;
    private final TransactionManager transactions;
    private final ActorRepository actorRepository;
    private final GenreRepository genreRepository;

    public MovieSqlRepository(Jdbc jdbc, TransactionManager transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.actorRepository = new ActorSqlRepository(jdbc);
        this.genreRepository = new GenreSqlRepository(jdbc);
    }

    @Override
    public Optional<Movie> findById(int id) {
        return jdbc.query(SELECT + " WHERE m.movie_id = ?", new Object[]{id},
                        rs -> MovieMapper.map(rs, "m_"))
                .stream()
                .findFirst();
    }

    @Override
    public List<Movie> findAll() {
        return jdbc.query(SELECT + " ORDER BY m.movie_id", new Object[0],
                rs -> MovieMapper.map(rs, "m_"));
    }

    @Override
    public Movie insert(Movie movie) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Movie (title, release_year, duration_minutes) VALUES (?, ?, ?)",
                new Object[]{movie.title(), movie.releaseYear(), movie.durationMinutes()});
        return movie.withId(id);
    }

    @Override
    public Optional<MovieDetail> findDetail(int id) {
        Map<Integer, Actor> actors = new LinkedHashMap<>();
        Map<Integer, Genre> genres = new LinkedHashMap<>();
        Movie[] movie = new Movie[1];
        jdbc.query(DETAIL_SELECT, new Object[]{id}, rs -> {
            if (movie[0] == null) {
                movie[0] = MovieMapper.map(rs, "m_");
            }
            Actor actor = ActorMapper.map(rs, "a_");
            if (actor != null) {
                actors.putIfAbsent(actor.id(), actor);
            }
            Genre genre = GenreMapper.map(rs, "g_");
            if (genre != null) {
                genres.putIfAbsent(genre.id(), genre);
            }
            return null;
        });
        if (movie[0] == null) {
            return Optional.empty();
        }
        return Optional.of(new MovieDetail(
                movie[0], new ArrayList<>(actors.values()), new ArrayList<>(genres.values())));
    }

    @Override
    public MovieDetail insert(Movie movie, List<Integer> actorIds, List<Integer> genreIds) {
        return transactions.inTransaction(() -> {
            Movie saved = insert(movie);
            for (Integer actorId : actorIds) {
                jdbc.update("INSERT INTO dbo.MovieActor (movie_id, actor_id) VALUES (?, ?)",
                        new Object[]{saved.id(), actorId});
            }
            for (Integer genreId : genreIds) {
                jdbc.update("INSERT INTO dbo.MovieGenre (movie_id, genre_id) VALUES (?, ?)",
                        new Object[]{saved.id(), genreId});
            }
            List<Actor> actors = new ArrayList<>();
            for (Integer actorId : actorIds) {
                actors.add(actorRepository.findById(actorId)
                        .orElseThrow(() -> new NotFoundException(
                                "Actor " + actorId + " does not exist")));
            }
            List<Genre> genres = new ArrayList<>();
            for (Integer genreId : genreIds) {
                genres.add(genreRepository.findById(genreId)
                        .orElseThrow(() -> new NotFoundException(
                                "Genre " + genreId + " does not exist")));
            }
            return new MovieDetail(saved, actors, genres);
        });
    }
}
