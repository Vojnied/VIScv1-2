package cz.vsb.fei.jat.domain;

public record Movie(int id, String title, Integer releaseYear, Integer durationMinutes) {

    public Movie withId(int id) {
        return new Movie(id, title, releaseYear, durationMinutes);
    }
}
