package cz.vsb.fei.jat.domain;

public record MovieCopy(int id, Movie movie, RentalBranch branch, Format format, CopyCondition condition) {

    public MovieCopy withId(int id) {
        return new MovieCopy(id, movie, branch, format, condition);
    }
}
