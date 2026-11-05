package cz.vsb.fei.jat.domain;

/**
 * Storage/backend failure. Both the SQL and CSV backends wrap their problems
 * into this unchecked exception so callers never depend on a concrete backend.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
