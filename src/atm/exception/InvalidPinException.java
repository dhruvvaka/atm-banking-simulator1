package atm.exception;

// LAB EXP 7: custom exception
/**
 * Thrown when an entered PIN is incorrect or an authorization token is invalid.
 */
public class InvalidPinException extends BankException {
    public InvalidPinException(String message) {
        super(message, 401);
    }
}
