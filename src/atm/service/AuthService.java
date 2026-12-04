package atm.service;

import atm.exception.AccountLockedException;
import atm.exception.BankException;
import atm.exception.InvalidPinException;
import atm.model.Account;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles customer PIN verification, 3-attempt lockout, and session token management.
 */
public class AuthService {
    public static final int MAX_FAILED_ATTEMPTS = 3;

    private final Bank bank;
    private final ConcurrentHashMap<String, Integer> sessions = new ConcurrentHashMap<String, Integer>();

    public AuthService(Bank bank) {
        this.bank = bank;
    }

    public String login(int accountNumber, int pin) throws BankException {
        Account account = bank.getAccount(accountNumber);

        synchronized (account) {
            if (account.isLocked()) {
                throw new AccountLockedException(
                        "Account " + accountNumber + " is locked due to 3 consecutive wrong PIN attempts.");
            }

            if (account.getPin() != pin) {
                account.incrementFailedAttempts();
                if (account.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
                    account.setLocked(true);
                    throw new AccountLockedException(
                            "Account " + accountNumber + " has been locked after 3 consecutive wrong PIN attempts.");
                }
                int remaining = MAX_FAILED_ATTEMPTS - account.getFailedAttempts();
                throw new InvalidPinException("Invalid PIN. " + remaining + " attempt(s) remaining.");
            }

            account.resetFailedAttempts();
            String token = UUID.randomUUID().toString();
            // LAB EXP 10: wrapper classes, autoboxing, unboxing (int autoboxed to Integer)
            sessions.put(token, accountNumber);
            return token;
        }
    }

    public Account authenticate(String authorizationHeader) throws BankException {
        if (authorizationHeader == null || authorizationHeader.trim().isEmpty()) {
            throw new InvalidPinException("Missing Authorization token.");
        }
        String token = authorizationHeader.trim();
        if (token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length()).trim();
        }

        Integer boxedAccountNumber = sessions.get(token);
        if (boxedAccountNumber == null) {
            throw new InvalidPinException("Invalid or expired session token.");
        }
        // LAB EXP 10: wrapper classes, autoboxing, unboxing (Integer unboxed to int)
        int accountNumber = boxedAccountNumber;
        return bank.getAccount(accountNumber);
    }
}
