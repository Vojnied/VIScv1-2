package cz.vsb.fei.jat.domain;

public record RentalBranch(int id, String name, String address) {

    public RentalBranch withId(int id) {
        return new RentalBranch(id, name, address);
    }
}
