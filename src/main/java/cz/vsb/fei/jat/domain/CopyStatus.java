package cz.vsb.fei.jat.domain;

/**
 * A copy together with its derived availability: {@code available} is true
 * when the copy is in good condition and has no open rental item.
 */
public record CopyStatus(MovieCopy copy, boolean available) {

    /**
     * Human readable state: Available / Rented for good copies, otherwise the
     * physical condition (Damaged, Retired).
     */
    public String label() {
        if (copy.condition() != CopyCondition.GOOD) {
            return copy.condition().dbValue();
        }
        return available ? "Available" : "Rented";
    }
}
