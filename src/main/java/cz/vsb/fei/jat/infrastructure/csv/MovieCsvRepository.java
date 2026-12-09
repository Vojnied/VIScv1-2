package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.MovieRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MovieCsvRepository implements MovieRepository {

    private static final String TABLE = "Movie";
    private static final String MOVIE_ACTOR = "MovieActor";
    private static final String MOVIE_GENRE = "MovieGenre";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public MovieCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Movie> findById(int id) {
        Movie known = identityMap.get(Movie.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "movie_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Movie> findAll() {
        List<Movie> movies = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            movies.add(map(row));
        }
        return movies;
    }

    /**
     * Inserts exactly one movie row; cast/genres are added afterwards with
     * addActor/addGenre.
     */
    @Override
    public Movie insert(Movie movie) {
        int id = unit.nextId(TABLE, "movie_id");
        Map<String, String> row = new java.util.LinkedHashMap<>();
        row.put("movie_id", String.valueOf(id));
        row.put("title", movie.title());
        row.put("release_year", movie.releaseYear() == null ? "" : movie.releaseYear().toString());
        row.put("duration_minutes",
                movie.durationMinutes() == null ? "" : movie.durationMinutes().toString());
        unit.stage(TABLE, row);
        return identityMap.register(Movie.class, id, movie.withId(id));
    }

    @Override
    public void addActor(int movieId, int actorId) {
        Map<String, String> row = new java.util.LinkedHashMap<>();
        row.put("movie_id", String.valueOf(movieId));
        row.put("actor_id", String.valueOf(actorId));
        unit.stage(MOVIE_ACTOR, row);
    }

    @Override
    public void addGenre(int movieId, int genreId) {
        Map<String, String> row = new java.util.LinkedHashMap<>();
        row.put("movie_id", String.valueOf(movieId));
        row.put("genre_id", String.valueOf(genreId));
        unit.stage(MOVIE_GENRE, row);
    }

    @Override
    public Optional<MovieDetail> findDetail(int id) {
        Optional<Movie> movie = findById(id);
        if (movie.isEmpty()) {
            return Optional.empty();
        }
        List<Actor> movieActors = new ArrayList<>();
        for (Integer actorId : linkedIds(MOVIE_ACTOR, "actor_id", id)) {
            movieActors.add(unit.actors().findById(actorId)
                    .orElseThrow(() -> new NotFoundException(
                            "Actor " + actorId + " does not exist")));
        }
        List<Genre> movieGenres = new ArrayList<>();
        for (Integer genreId : linkedIds(MOVIE_GENRE, "genre_id", id)) {
            movieGenres.add(unit.genres().findById(genreId)
                    .orElseThrow(() -> new NotFoundException(
                            "Genre " + genreId + " does not exist")));
        }
        return Optional.of(new MovieDetail(movie.get(), movieActors, movieGenres));
    }

    private Movie map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "movie_id");
        Movie known = identityMap.get(Movie.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(Movie.class, id, new Movie(
                id,
                CsvLoader.required(row, "title"),
                CsvLoader.optionalInteger(row, "release_year"),
                CsvLoader.optionalInteger(row, "duration_minutes")));
    }

    private List<Integer> linkedIds(String table, String idColumn, int movieId) {
        List<Integer> ids = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(table)) {
            if (CsvLoader.integer(row, "movie_id") == movieId) {
                ids.add(CsvLoader.integer(row, idColumn));
            }
        }
        return ids;
    }

    @Override
    public void update(Movie movie) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
        Map<String, String> row = rows.stream()
                .filter(r -> CsvLoader.integer(r, "movie_id") == movie.id())
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Movie " + movie.id() + " does not exist"));
        row.put("title", movie.title());
        row.put("release_year", movie.releaseYear() == null ? "" : movie.releaseYear().toString());
        row.put("duration_minutes",
                movie.durationMinutes() == null ? "" : movie.durationMinutes().toString());
        unit.replace(TABLE, rows);
        invalidate(movie.id());
    }

    @Override
    public void delete(int movieId) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
        if (!rows.removeIf(r -> CsvLoader.integer(r, "movie_id") == movieId)) {
            throw new NotFoundException("Movie " + movieId + " does not exist");
        }
        unit.replace(TABLE, rows);
        invalidate(movieId);
    }

    @Override
    public void removeActors(int movieId) {
        removeLinks(MOVIE_ACTOR, movieId);
    }

    @Override
    public void removeGenres(int movieId) {
        removeLinks(MOVIE_GENRE, movieId);
    }

    private void removeLinks(String table, int movieId) {
        List<Map<String, String>> rows = unit.rowsForWrite(table);
        rows.removeIf(r -> CsvLoader.integer(r, "movie_id") == movieId);
        unit.replace(table, rows);
    }

    /** Copies and rentals embed the movie, so they are rebuilt on the next read. */
    private void invalidate(int movieId) {
        identityMap.remove(Movie.class, movieId);
        identityMap.removeAll(cz.vsb.fei.jat.domain.MovieCopy.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.Rental.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.RentalItem.class);
    }
}
