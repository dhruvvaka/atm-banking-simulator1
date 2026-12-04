package atm.model;

import atm.exception.BankException;

// LAB EXP 5: interface
/**
 * Contract for objects that support basic deposit, withdrawal, and balance queries.
 */
public interface Transactable {
    void deposit(double amount) throws BankException;

    void withdraw(double amount) throws BankException;

    double getBalance();
}
