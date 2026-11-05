package cz.vsb.fei.jat.domain;

import java.util.List;

public record MovieDetail(Movie movie, List<Actor> actors, List<Genre> genres) {

    public MovieDetail {
        actors = List.copyOf(actors);
        genres = List.copyOf(genres);
    }
}
