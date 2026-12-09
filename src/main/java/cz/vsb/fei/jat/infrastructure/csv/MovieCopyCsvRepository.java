package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.CopyCondition;
import cz.vsb.fei.jat.domain.Format;
import cz.vsb.fei.jat.domain.Movie;
import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.domain.Rental;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.RentalItem;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.MovieCopyRepository;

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
    private static final String ITEM_TABLE = "RentalItem";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public MovieCopyCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<MovieCopy> findById(int id) {
        MovieCopy known = identityMap.get(MovieCopy.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "copy_id") == id)
                .findFirst()
                .map(row -> mapCopy(row, moviesById(), branchesById()));
    }

    @Override
    public List<MovieCopy> findAll() {
        Map<Integer, Movie> moviesById = moviesById();
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<MovieCopy> copies = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            copies.add(mapCopy(row, moviesById, branchesById));
        }
        return copies;
    }

    @Override
    public MovieCopy insert(MovieCopy copy) {
        int id = unit.nextId(TABLE, "copy_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("copy_id", String.valueOf(id));
        row.put("movie_id", String.valueOf(copy.movie().id()));
        row.put("branch_id", String.valueOf(copy.branch().id()));
        row.put("format", copy.format().dbValue());
        row.put("copy_condition", copy.condition().dbValue());
        unit.stageAppend(TABLE, row);
        return identityMap.register(MovieCopy.class, id, copy.withId(id));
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

    private MovieCopy mapCopy(Map<String, String> row, Map<Integer, Movie> moviesById,
                              Map<Integer, RentalBranch> branchesById) {
        int id = CsvLoader.integer(row, "copy_id");
        MovieCopy known = identityMap.get(MovieCopy.class, id);
        if (known != null) {
            return known;
        }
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
        return identityMap.register(MovieCopy.class, id, new MovieCopy(
                id,
                movie,
                branch,
                Format.fromDb(CsvLoader.required(row, "format")),
                CopyCondition.fromDb(CsvLoader.required(row, "copy_condition"))));
    }

    private Map<Integer, Movie> moviesById() {
        Map<Integer, Movie> result = new HashMap<>();
        for (Movie movie : unit.movies().findAll()) {
            result.put(movie.id(), movie);
        }
        return result;
    }

    private Map<Integer, RentalBranch> branchesById() {
        Map<Integer, RentalBranch> result = new HashMap<>();
        for (RentalBranch branch : unit.branches().findAll()) {
            result.put(branch.id(), branch);
        }
        return result;
    }

    private Set<Integer> openCopyIds() {
        Set<Integer> result = new HashSet<>();
        for (Map<String, String> row : unit.loader().rows(ITEM_TABLE)) {
            if (CsvLoader.date(row, "return_date") == null) {
                result.add(CsvLoader.integer(row, "copy_id"));
            }
        }
        return result;
    }

    @Override
    public void update(MovieCopy copy) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
        Map<String, String> row = rows.stream()
                .filter(candidate -> CsvLoader.integer(candidate, "copy_id") == copy.id())
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Copy " + copy.id() + " does not exist"));
        row.put("branch_id", String.valueOf(copy.branch().id()));
        row.put("copy_condition", copy.condition().dbValue());
        unit.stageReplace(TABLE, rows);
        identityMap.remove(MovieCopy.class, copy.id());
        forgetCachedRentals();
    }

    private void forgetCachedRentals() {
        identityMap.removeAll(Rental.class);
        identityMap.removeAll(RentalItem.class);
    }
}
