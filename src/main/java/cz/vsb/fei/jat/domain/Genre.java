package cz.vsb.fei.jat.domain;

public record Genre(int id, String name) {

    public Genre withId(int id) {
        return new Genre(id, name);
    }
}
