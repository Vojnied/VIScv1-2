package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.Employee;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository {

    Optional<Employee> findById(int id);

    List<Employee> findAll();

    Employee insert(Employee employee);

    List<Employee> findByBranch(int branchId);
}
