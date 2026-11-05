package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.Employee;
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

    public EmployeeSqlRepository(Jdbc jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Employee> findById(int id) {
        return jdbc.query(SELECT + " WHERE e.employee_id = ?", new Object[]{id},
                        rs -> EmployeeMapper.map(rs, "e_"))
                .stream()
                .findFirst();
    }

    @Override
    public List<Employee> findAll() {
        return jdbc.query(SELECT + " ORDER BY e.employee_id", new Object[0],
                rs -> EmployeeMapper.map(rs, "e_"));
    }

    @Override
    public Employee insert(Employee employee) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.Employee (branch_id, first_name, last_name) VALUES (?, ?, ?)",
                new Object[]{employee.branch().id(), employee.firstName(), employee.lastName()});
        return employee.withId(id);
    }

    @Override
    public List<Employee> findByBranch(int branchId) {
        return jdbc.query(SELECT + " WHERE e.branch_id = ? ORDER BY e.employee_id",
                new Object[]{branchId}, rs -> EmployeeMapper.map(rs, "e_"));
    }
}
