package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Employee;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.EmployeeMapper;
import cz.vsb.fei.jat.repository.EmployeeRepository;

import java.util.List;
import java.util.Optional;

public class EmployeeSqlRepository implements EmployeeRepository {

    private static final String SELECT =
            "SELECT e.employee_id AS e_id, e.first_name AS e_first_name, e.last_name AS e_last_name, "
                    + "b.branch_id AS e_branch_id, b.name AS e_branch_name, b.address AS e_branch_address "
                    + "FROM dbo.Employee e JOIN dbo.RentalBranch b ON b.branch_id = e.branch_id";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public EmployeeSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<Employee> findById(int id) {
        Employee known = identityMap.get(Employee.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE e.employee_id = ?", new Object[]{id},
                        rs -> EmployeeMapper.map(rs, "e_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<Employee> findAll() {
        return jdbc.query(SELECT + " ORDER BY e.employee_id", new Object[0],
                rs -> EmployeeMapper.map(rs, "e_", identityMap));
    }

    @Override
    public Employee insert(Employee employee) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Employee (branch_id, first_name, last_name) VALUES (?, ?, ?)",
                new Object[]{employee.branch().id(), employee.firstName(), employee.lastName()});
        return identityMap.register(Employee.class, id, employee.withId(id));
    }

    @Override
    public List<Employee> findByBranch(int branchId) {
        return jdbc.query(SELECT + " WHERE e.branch_id = ? ORDER BY e.employee_id",
                new Object[]{branchId}, rs -> EmployeeMapper.map(rs, "e_", identityMap));
    }
}
