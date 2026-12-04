package atm.exception;

// LAB EXP 7: custom exception
/**
 * Thrown when the requested account number does not exist.
 */
public class AccountNotFoundException extends BankException {
    public AccountNotFoundException(String message) {
        super(message, 404);
    }
}
