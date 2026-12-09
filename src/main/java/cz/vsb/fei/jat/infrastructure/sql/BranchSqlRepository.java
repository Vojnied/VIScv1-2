package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.BranchMapper;
import cz.vsb.fei.jat.repository.RentalBranchRepository;

import java.util.List;
import java.util.Optional;

public class BranchSqlRepository implements RentalBranchRepository {

    private static final String SELECT =
            "SELECT branch_id AS b_id, name AS b_name, address AS b_address FROM dbo.RentalBranch";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public BranchSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<RentalBranch> findById(int id) {
        RentalBranch known = identityMap.get(RentalBranch.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE branch_id = ?", new Object[]{id},
                        rs -> BranchMapper.map(rs, "b_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<RentalBranch> findAll() {
        return jdbc.query(SELECT + " ORDER BY branch_id", new Object[0],
                rs -> BranchMapper.map(rs, "b_", identityMap));
    }

    @Override
    public RentalBranch insert(RentalBranch branch) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.RentalBranch (name, address) VALUES (?, ?)",
                new Object[]{branch.name(), branch.address()});
        return identityMap.register(RentalBranch.class, id, branch.withId(id));
    }
}
