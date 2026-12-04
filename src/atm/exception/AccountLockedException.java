package atm.exception;

// LAB EXP 7: custom exception
/**
 * Thrown when an operation is attempted on a locked account.
 */
public class AccountLockedException extends BankException {
    public AccountLockedException(String message) {
        super(message, 403);
    }
}
