package cz.vsb.fei.jat.domain;

public record Employee(int id, RentalBranch branch, String firstName, String lastName) {

    public Employee withId(int id) {
        return new Employee(id, branch, firstName, lastName);
    }
}
