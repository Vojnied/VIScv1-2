package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.repository.RentalBranchRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BranchCsvRepository implements RentalBranchRepository {

    private static final String TABLE = "RentalBranch";

    private final CsvLoader loader;

    public BranchCsvRepository(CsvLoader loader) {
        this.loader = loader;
    }

    @Override
    public Optional<RentalBranch> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "branch_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<RentalBranch> findAll() {
        List<RentalBranch> branches = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            branches.add(map(row));
        }
        return branches;
    }

    @Override
    public RentalBranch insert(RentalBranch branch) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("branch_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("branch_id", String.valueOf(id));
        row.put("name", branch.name());
        row.put("address", branch.address());
        table.append(row);
        return branch.withId(id);
    }

    private RentalBranch map(Map<String, String> row) {
        return new RentalBranch(
                CsvLoader.integer(row, "branch_id"),
                CsvLoader.required(row, "name"),
                CsvLoader.required(row, "address"));
    }
}
