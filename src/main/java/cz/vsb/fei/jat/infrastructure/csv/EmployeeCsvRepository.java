package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.NotFoundException;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.repository.EmployeeRepository;
import cz.vsb.fei.jat.repository.RentalBranchRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class EmployeeCsvRepository implements EmployeeRepository {

    private static final String TABLE = "Employee";

    private final CsvLoader loader;
    private final RentalBranchRepository branches;

    public EmployeeCsvRepository(CsvLoader loader, RentalBranchRepository branches) {
        this.loader = loader;
        this.branches = branches;
    }

    @Override
    public Optional<Employee> findById(int id) {
        return loader.rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "employee_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Employee> findAll() {
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<Employee> employees = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            employees.add(map(row, branchesById));
        }
        return employees;
    }

    @Override
    public Employee insert(Employee employee) {
        CsvTable table = loader.table(TABLE);
        int id = table.nextId("employee_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("employee_id", String.valueOf(id));
        row.put("branch_id", String.valueOf(employee.branch().id()));
        row.put("first_name", employee.firstName());
        row.put("last_name", employee.lastName());
        table.append(row);
        return employee.withId(id);
    }

    @Override
    public List<Employee> findByBranch(int branchId) {
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<Employee> employees = new ArrayList<>();
        for (Map<String, String> row : loader.rows(TABLE)) {
            if (CsvLoader.integer(row, "branch_id") == branchId) {
                employees.add(map(row, branchesById));
            }
        }
        return employees;
    }

    private Employee map(Map<String, String> row) {
        return map(row, branchesById());
    }

    private Employee map(Map<String, String> row, Map<Integer, RentalBranch> branchesById) {
        int branchId = CsvLoader.integer(row, "branch_id");
        RentalBranch branch = branchesById.get(branchId);
        if (branch == null) {
            throw new NotFoundException("Rental branch " + branchId + " does not exist");
        }
        return new Employee(
                CsvLoader.integer(row, "employee_id"),
                branch,
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name"));
    }

    private Map<Integer, RentalBranch> branchesById() {
        Map<Integer, RentalBranch> result = new HashMap<>();
        for (RentalBranch branch : branches.findAll()) {
            result.put(branch.id(), branch);
        }
        return result;
    }
}
