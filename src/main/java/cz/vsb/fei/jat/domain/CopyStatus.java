package cz.vsb.fei.jat.domain;

public record CopyStatus(MovieCopy copy, boolean available) {

    public String label() {
        if (copy.condition() != CopyCondition.GOOD) {
            return copy.condition().dbValue();
        }
        return available ? "Available" : "Rented";
    }
}
