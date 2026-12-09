package cz.vsb.fei.jat.domain;

/**
 * The signed-in user does not have the role or the ownership required by an
 * operation.
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
