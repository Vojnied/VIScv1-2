package cz.vsb.fei.jat.domain;

/**
 * A requested entity does not exist.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
