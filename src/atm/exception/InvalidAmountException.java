package atm.exception;

// LAB EXP 7: custom exception
/**
 * Thrown when a monetary amount, PIN format, or numeric input is invalid.
 */
public class InvalidAmountException extends BankException {
    public InvalidAmountException(String message) {
        super(message, 400);
    }
}
