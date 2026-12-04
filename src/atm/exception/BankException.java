package atm.exception;

// LAB EXP 6: packages
// LAB EXP 7: custom exception
/**
 * Base custom checked exception for all banking errors.
 * Carries an HTTP status code so the API layer can return the matching response.
 */
public class BankException extends Exception {
    private final int statusCode;

    public BankException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
