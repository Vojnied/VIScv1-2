package cz.vsb.fei.jat.domain;

import java.util.List;

/**
 * Read model of one catalog entry: the movie, its genres and cast and every
 * copy with its availability. Built in one unit of work for the catalog view.
 */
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
