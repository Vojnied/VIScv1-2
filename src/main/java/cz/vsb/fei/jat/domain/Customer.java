package cz.vsb.fei.jat.domain;

public record Customer(int id, String firstName, String lastName, String phone) {

    public Customer withId(int id) {
        return new Customer(id, firstName, lastName, phone);
    }
}
