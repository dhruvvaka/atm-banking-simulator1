package atm.exception;

// LAB EXP 7: custom exception
/**
 * Thrown when a withdrawal or transfer violates minimum balance or overdraft rules.
 */
public class InsufficientFundsException extends BankException {
    public InsufficientFundsException(String message) {
        super(message, 400);
    }
}
