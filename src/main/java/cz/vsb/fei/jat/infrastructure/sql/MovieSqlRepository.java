package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.ActorMapper;
import cz.vsb.fei.jat.infrastructure.sql.mapper.GenreMapper;
import cz.vsb.fei.jat.infrastructure.sql.mapper.MovieMapper;
import cz.vsb.fei.jat.repository.MovieRepository;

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
    private final IdentityMap identityMap;

    public MovieSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Movie> findById(int id) {
        Movie known = identityMap.get(Movie.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE m.movie_id = ?", new Object[]{id},
                        rs -> MovieMapper.map(rs, "m_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<Movie> findAll() {
        return jdbc.query(SELECT + " ORDER BY m.movie_id", new Object[0],
                rs -> MovieMapper.map(rs, "m_", identityMap));
    }

    @Override
    public Movie insert(Movie movie) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Movie (title, release_year, duration_minutes) VALUES (?, ?, ?)",
                new Object[]{movie.title(), movie.releaseYear(), movie.durationMinutes()});
        return identityMap.register(Movie.class, id, movie.withId(id));
    }

    @Override
    public Optional<MovieDetail> findDetail(int id) {
        Map<Integer, Actor> actors = new LinkedHashMap<>();
        Map<Integer, Genre> genres = new LinkedHashMap<>();
        Movie[] movie = new Movie[1];
        jdbc.query(DETAIL_SELECT, new Object[]{id}, rs -> {
            if (movie[0] == null) {
                movie[0] = MovieMapper.map(rs, "m_", identityMap);
            }
            Actor actor = ActorMapper.map(rs, "a_", identityMap);
            if (actor != null) {
                actors.putIfAbsent(actor.id(), actor);
            }
            Genre genre = GenreMapper.map(rs, "g_", identityMap);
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

    /**
     * Adds exactly one movie-actor link row.
     */
    @Override
    public void addActor(int movieId, int actorId) {
        jdbc.update("INSERT INTO dbo.MovieActor (movie_id, actor_id) VALUES (?, ?)",
                new Object[]{movieId, actorId});
    }

    /**
     * Adds exactly one movie-genre link row.
     */
    @Override
    public void addGenre(int movieId, int genreId) {
        jdbc.update("INSERT INTO dbo.MovieGenre (movie_id, genre_id) VALUES (?, ?)",
                new Object[]{movieId, genreId});
    }

    @Override
    public void update(Movie movie) {
        int rows = jdbc.update("UPDATE dbo.Movie SET title = ?, release_year = ?, "
                        + "duration_minutes = ? WHERE movie_id = ?",
                new Object[]{movie.title(), movie.releaseYear(), movie.durationMinutes(),
                        movie.id()});
        if (rows == 0) {
            throw new cz.vsb.fei.jat.domain.NotFoundException("Movie " + movie.id() + " does not exist");
        }
        invalidate(movie.id());
    }

    @Override
    public void delete(int movieId) {
        int rows = jdbc.update("DELETE FROM dbo.Movie WHERE movie_id = ?", new Object[]{movieId});
        if (rows == 0) {
            throw new cz.vsb.fei.jat.domain.NotFoundException("Movie " + movieId + " does not exist");
        }
        invalidate(movieId);
    }

    @Override
    public void removeActors(int movieId) {
        jdbc.update("DELETE FROM dbo.MovieActor WHERE movie_id = ?", new Object[]{movieId});
    }

    @Override
    public void removeGenres(int movieId) {
        jdbc.update("DELETE FROM dbo.MovieGenre WHERE movie_id = ?", new Object[]{movieId});
    }

    /** Copies and rentals embed the movie, so they are rebuilt on the next read. */
    private void invalidate(int movieId) {
        identityMap.remove(Movie.class, movieId);
        identityMap.removeAll(cz.vsb.fei.jat.domain.MovieCopy.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.Rental.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.RentalItem.class);
    }
}
