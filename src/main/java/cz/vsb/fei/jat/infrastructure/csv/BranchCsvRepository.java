package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.RentalBranchRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BranchCsvRepository implements RentalBranchRepository {

    private static final String TABLE = "RentalBranch";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public BranchCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<RentalBranch> findById(int id) {
        RentalBranch known = identityMap.get(RentalBranch.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "branch_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<RentalBranch> findAll() {
        List<RentalBranch> branches = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            branches.add(map(row));
        }
        return branches;
    }

    @Override
    public RentalBranch insert(RentalBranch branch) {
        int id = unit.nextId(TABLE, "branch_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("branch_id", String.valueOf(id));
        row.put("name", branch.name());
        row.put("address", branch.address());
        unit.stageAppend(TABLE, row);
        return identityMap.register(RentalBranch.class, id, branch.withId(id));
    }

    private RentalBranch map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "branch_id");
        RentalBranch known = identityMap.get(RentalBranch.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(RentalBranch.class, id, new RentalBranch(
                id,
                CsvLoader.required(row, "name"),
                CsvLoader.required(row, "address")));
    }
}
