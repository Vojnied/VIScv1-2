package cz.vsb.fei.jat.domain;

/**
 * A request was valid structurally but violates a business rule
 * (for example renting a copy that is already rented).
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
