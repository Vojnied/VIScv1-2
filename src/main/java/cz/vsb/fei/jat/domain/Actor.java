package cz.vsb.fei.jat.domain;

public record Actor(int id, String firstName, String lastName) {

    public Actor withId(int id) {
        return new Actor(id, firstName, lastName);
    }
}
