package cz.vsb.fei.jat.domain;

import java.util.List;

//Catalog entry: movie with its genres, cast and copies
public record MovieSummary(Movie movie, List<Genre> genres, List<Actor> actors,
                           List<CopyStatus> copies) {

    public MovieSummary {
        genres = List.copyOf(genres);
        actors = List.copyOf(actors);
        copies = List.copyOf(copies);
    }

    public List<CopyStatus> availableCopies() {
        return copies.stream().filter(CopyStatus::available).toList();
    }

    public int availableCount() {
        return availableCopies().size();
    }
}
