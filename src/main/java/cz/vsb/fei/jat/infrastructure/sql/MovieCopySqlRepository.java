package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.MovieCopy;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.CopyMapper;
import cz.vsb.fei.jat.repository.MovieCopyRepository;

import java.util.List;
import java.util.Optional;

public class MovieCopySqlRepository implements MovieCopyRepository {

    private static final String SELECT =
            "SELECT mc.copy_id AS mc_id, mc.format AS mc_format, "
                    + "mc.copy_condition AS mc_condition, "
                    + "m.movie_id AS mc_movie_id, m.title AS mc_movie_title, "
                    + "m.release_year AS mc_movie_release_year, "
                    + "m.duration_minutes AS mc_movie_duration_minutes, "
                    + "b.branch_id AS mc_branch_id, b.name AS mc_branch_name, "
                    + "b.address AS mc_branch_address "
                    + "FROM dbo.MovieCopy mc "
                    + "JOIN dbo.Movie m ON m.movie_id = mc.movie_id "
                    + "JOIN dbo.RentalBranch b ON b.branch_id = mc.branch_id";

    private static final String NO_OPEN_ITEM =
            "NOT EXISTS (SELECT 1 FROM dbo.RentalItem ri "
                    + "WHERE ri.copy_id = mc.copy_id AND ri.return_date IS NULL)";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public MovieCopySqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<MovieCopy> findById(int id) {
        MovieCopy known = identityMap.get(MovieCopy.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE mc.copy_id = ?", new Object[]{id},
                        rs -> CopyMapper.map(rs, "mc_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<MovieCopy> findAll() {
        return jdbc.query(SELECT + " ORDER BY mc.copy_id", new Object[0],
                rs -> CopyMapper.map(rs, "mc_", identityMap));
    }

    @Override
    public MovieCopy insert(MovieCopy copy) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.MovieCopy (movie_id, branch_id, format, copy_condition) "
                        + "VALUES (?, ?, ?, ?)",
                new Object[]{copy.movie().id(), copy.branch().id(),
                        copy.format().dbValue(), copy.condition().dbValue()});
        return identityMap.register(MovieCopy.class, id, copy.withId(id));
    }

    @Override
    public List<MovieCopy> findByMovie(int movieId) {
        return jdbc.query(SELECT + " WHERE mc.movie_id = ? ORDER BY mc.copy_id",
                new Object[]{movieId}, rs -> CopyMapper.map(rs, "mc_", identityMap));
    }

    @Override
    public List<MovieCopy> findAvailableByMovie(int movieId) {
        return jdbc.query(SELECT + " WHERE mc.movie_id = ? AND mc.copy_condition = N'Good' AND "
                        + NO_OPEN_ITEM + " ORDER BY mc.copy_id",
                new Object[]{movieId}, rs -> CopyMapper.map(rs, "mc_", identityMap));
    }

    @Override
    public boolean isAvailable(int copyId) {
        List<Integer> counts = jdbc.query(
                "SELECT COUNT(*) AS available_count FROM dbo.MovieCopy mc "
                        + "WHERE mc.copy_id = ? AND mc.copy_condition = N'Good' AND " + NO_OPEN_ITEM,
                new Object[]{copyId}, rs -> rs.getInt("available_count"));
        return !counts.isEmpty() && counts.get(0) > 0;
    }

    @Override
    public void update(MovieCopy copy) {
        int rows = jdbc.update("UPDATE dbo.MovieCopy SET branch_id = ?, copy_condition = ? "
                        + "WHERE copy_id = ?",
                new Object[]{copy.branch().id(), copy.condition().dbValue(), copy.id()});
        if (rows == 0) {
            throw new cz.vsb.fei.jat.domain.NotFoundException("Copy " + copy.id() + " does not exist");
        }
        identityMap.remove(MovieCopy.class, copy.id());
        invalidateRentals();
    }

    /** Aggregates built from the changed row must be rebuilt on the next read. */
    private void invalidateRentals() {
        identityMap.removeAll(cz.vsb.fei.jat.domain.Rental.class);
        identityMap.removeAll(cz.vsb.fei.jat.domain.RentalItem.class);
    }
}
