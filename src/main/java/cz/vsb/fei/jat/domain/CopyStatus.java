package cz.vsb.fei.jat.domain;

//Copy together with whether it can be rented right now
public record CopyStatus(MovieCopy copy, boolean available) {

    //Text shown in the UI: Available, Rented, Damaged or Retired
    public String label() {
        if (copy.condition() != CopyCondition.GOOD) {
            return copy.condition().dbValue();
        }
        return available ? "Available" : "Rented";
    }
}
