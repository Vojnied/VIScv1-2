package cz.vsb.fei.jat.domain;

/**
 * Login or registration request cannot be satisfied (wrong credentials or a
 * username that is already taken).
 */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}
