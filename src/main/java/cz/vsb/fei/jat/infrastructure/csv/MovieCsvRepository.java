package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Actor;
import cz.vsb.fei.jat.domain.Genre;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieDetail;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.repository.ActorRepository;
import cz.vsb.fei.jat.repository.GenreRepository;
import cz.vsb.fei.jat.repository.MovieRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MovieCsvRepository implements MovieRepository {

    private static final String TABLE = "Movie";
    private static final String MOVIE_ACTOR = "MovieActor";
    private static final String MOVIE_GENRE = "MovieGenre";

    private final CsvLoader loader;
    private final ActorRepository actors;
    private final GenreRepository genres;

    public MovieCsvRepository(CsvLoader loader, ActorRepository actors, GenreRepository genres) {
        this.loader = loader;
        this.actors = actors;
        this.genres = genres;
    }

    @Override
    public Optional<Movie> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "movie_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Movie> findAll() {
        List<Movie> movies = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            movies.add(map(row));
        }
        return movies;
    }

    @Override
    public Movie insert(Movie movie) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("movie_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("movie_id", String.valueOf(id));
        row.put("title", movie.title());
        row.put("release_year", movie.releaseYear() == null ? "" : movie.releaseYear().toString());
        row.put("duration_minutes",
                movie.durationMinutes() == null ? "" : movie.durationMinutes().toString());
        table.append(row);
        return movie.withId(id);
    }

    @Override
    public Optional<MovieDetail> findDetail(int id) {
        Optional<Movie> movie = findById(id);
        if (movie.isEmpty()) {
            return Optional.empty();
        }
        List<Actor> movieActors = new ArrayList<>();
        for (Integer actorId : linkedIds(MOVIE_ACTOR, "actor_id", id)) {
            movieActors.add(actors.findById(actorId)
                    .orElseThrow(() -> new NotFoundException(
                            "Actor " + actorId + " does not exist")));
        }
        List<Genre> movieGenres = new ArrayList<>();
        for (Integer genreId : linkedIds(MOVIE_GENRE, "genre_id", id)) {
            movieGenres.add(genres.findById(genreId)
                    .orElseThrow(() -> new NotFoundException(
                            "Genre " + genreId + " does not exist")));
        }
        return Optional.of(new MovieDetail(movie.get(), movieActors, movieGenres));
    }

    @Override
    public MovieDetail insert(Movie movie, List<Integer> actorIds, List<Integer> genreIds) {
        List<Actor> movieActors = new ArrayList<>();
        for (Integer actorId : actorIds) {
            movieActors.add(actors.findById(actorId)
                    .orElseThrow(() -> new NotFoundException(
                            "Actor " + actorId + " does not exist")));
        }
        List<Genre> movieGenres = new ArrayList<>();
        for (Integer genreId : genreIds) {
            movieGenres.add(genres.findById(genreId)
                    .orElseThrow(() -> new NotFoundException(
                            "Genre " + genreId + " does not exist")));
        }
        Movie saved = insert(movie);
        for (Integer actorId : actorIds) {
            appendLink(MOVIE_ACTOR, "actor_id", saved.id(), actorId);
        }
        for (Integer genreId : genreIds) {
            appendLink(MOVIE_GENRE, "genre_id", saved.id(), genreId);
        }
        return new MovieDetail(saved, movieActors, movieGenres);
    }

    private Movie map(Map<String, String> row) {
        return new Movie(
                CsvLoader.integer(row, "movie_id"),
                CsvLoader.required(row, "title"),
                CsvLoader.optionalInteger(row, "release_year"),
                CsvLoader.optionalInteger(row, "duration_minutes"));
    }

    private List<Integer> linkedIds(String table, String idColumn, int movieId) {
        List<Integer> ids = new ArrayList<>();
        for (Map<String, String> row : loader.rows(table)) {
            if (CsvLoader.integer(row, "movie_id") == movieId) {
                ids.add(CsvLoader.integer(row, idColumn));
            }
        }
        return ids;
    }

    private void appendLink(String table, String idColumn, int movieId, int linkedId) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("movie_id", String.valueOf(movieId));
        row.put(idColumn, String.valueOf(linkedId));
        loader.table(table).append(row);
    }
}
