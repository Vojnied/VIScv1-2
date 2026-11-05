package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.repository.MovieCopyRepository;
import cz.vsb.fei.jat.repository.MovieRepository;
import cz.vsb.fei.jat.repository.RentalBranchRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MovieCopyCsvRepository implements MovieCopyRepository {

    private static final String TABLE = "MovieCopy";
    private static final String ITEM = "RentalItem";

    private final CsvLoader loader;
    private final MovieRepository movies;
    private final RentalBranchRepository branches;

    public MovieCopyCsvRepository(CsvLoader loader, MovieRepository movies,
                                  RentalBranchRepository branches) {
        this.loader = loader;
        this.movies = movies;
        this.branches = branches;
    }

    @Override
    public Optional<MovieCopy> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "copy_id") == id)
                .findFirst()
                .map(row -> map(row, moviesById(), branchesById()));
    }

    @Override
    public List<MovieCopy> findAll() {
        Map<Integer, Movie> moviesById = moviesById();
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<MovieCopy> copies = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            copies.add(map(row, moviesById, branchesById));
        }
        return copies;
    }

    @Override
    public MovieCopy insert(MovieCopy copy) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("copy_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("copy_id", String.valueOf(id));
        row.put("movie_id", String.valueOf(copy.movie().id()));
        row.put("branch_id", String.valueOf(copy.branch().id()));
        row.put("format", copy.format().dbValue());
        row.put("copy_condition", copy.condition().dbValue());
        table.append(row);
        return copy.withId(id);
    }

    @Override
    public List<MovieCopy> findByMovie(int movieId) {
        List<MovieCopy> result = new ArrayList<>();
        for (MovieCopy copy : findAll()) {
            if (copy.movie().id() == movieId) {
                result.add(copy);
            }
        }
        return result;
    }

    @Override
    public List<MovieCopy> findAvailableByMovie(int movieId) {
        Set<Integer> openCopies = openCopyIds();
        List<MovieCopy> result = new ArrayList<>();
        for (MovieCopy copy : findAll()) {
            if (copy.movie().id() == movieId
                    && copy.condition() == CopyCondition.GOOD
                    && !openCopies.contains(copy.id())) {
                result.add(copy);
            }
        }
        return result;
    }

    @Override
    public boolean isAvailable(int copyId) {
        Optional<MovieCopy> copy = findById(copyId);
        return copy.isPresent()
                && copy.get().condition() == CopyCondition.GOOD
                && !openCopyIds().contains(copyId);
    }

    private MovieCopy map(Map<String, String> row, Map<Integer, Movie> moviesById,
                          Map<Integer, RentalBranch> branchesById) {
        int movieId = CsvLoader.integer(row, "movie_id");
        Movie movie = moviesById.get(movieId);
        if (movie == null) {
            throw new NotFoundException("Movie " + movieId + " does not exist");
        }
        int branchId = CsvLoader.integer(row, "branch_id");
        RentalBranch branch = branchesById.get(branchId);
        if (branch == null) {
            throw new NotFoundException("Rental branch " + branchId + " does not exist");
        }
        return new MovieCopy(
                CsvLoader.integer(row, "copy_id"),
                movie,
                branch,
                Format.fromDb(CsvLoader.required(row, "format")),
                CopyCondition.fromDb(CsvLoader.required(row, "copy_condition")));
    }

    private Map<Integer, Movie> moviesById() {
        Map<Integer, Movie> result = new HashMap<>();
        for (Movie movie : movies.findAll()) {
            result.put(movie.id(), movie);
        }
        return result;
    }

    private Map<Integer, RentalBranch> branchesById() {
        Map<Integer, RentalBranch> result = new HashMap<>();
        for (RentalBranch branch : branches.findAll()) {
            result.put(branch.id(), branch);
        }
        return result;
    }

    private Set<Integer> openCopyIds() {
        Set<Integer> result = new HashSet<>();
        for (Map<String, String> row : loader.rows(ITEM)) {
            if (CsvLoader.date(row, "return_date") == null) {
                result.add(CsvLoader.integer(row, "copy_id"));
            }
        }
        return result;
    }
}
