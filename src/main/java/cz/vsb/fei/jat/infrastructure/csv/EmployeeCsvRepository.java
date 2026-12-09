package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.domain.RentalBranch;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.EmployeeRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class EmployeeCsvRepository implements EmployeeRepository {

    private static final String TABLE = "Employee";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public EmployeeCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Employee> findById(int id) {
        Employee known = identityMap.get(Employee.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "employee_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<Employee> findAll() {
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<Employee> employees = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            employees.add(map(row, branchesById));
        }
        return employees;
    }

    @Override
    public Employee insert(Employee employee) {
        int id = unit.nextId(TABLE, "employee_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("employee_id", String.valueOf(id));
        row.put("branch_id", String.valueOf(employee.branch().id()));
        row.put("first_name", employee.firstName());
        row.put("last_name", employee.lastName());
        unit.stageAppend(TABLE, row);
        return identityMap.register(Employee.class, id, employee.withId(id));
    }

    @Override
    public List<Employee> findByBranch(int branchId) {
        Map<Integer, RentalBranch> branchesById = branchesById();
        List<Employee> employees = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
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
        int id = CsvLoader.integer(row, "employee_id");
        Employee known = identityMap.get(Employee.class, id);
        if (known != null) {
            return known;
        }
        int branchId = CsvLoader.integer(row, "branch_id");
        RentalBranch branch = branchesById.get(branchId);
        if (branch == null) {
            throw new NotFoundException("Rental branch " + branchId + " does not exist");
        }
        return identityMap.register(Employee.class, id, new Employee(
                id,
                branch,
                CsvLoader.required(row, "first_name"),
                CsvLoader.required(row, "last_name")));
    }

    private Map<Integer, RentalBranch> branchesById() {
        Map<Integer, RentalBranch> result = new HashMap<>();
        for (RentalBranch branch : unit.branches().findAll()) {
            result.put(branch.id(), branch);
        }
        return result;
    }
}
