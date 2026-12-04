package atm.service;

import atm.exception.AccountLockedException;
import atm.exception.AccountNotFoundException;
import atm.exception.BankException;
import atm.exception.InvalidAmountException;
import atm.model.Account;
import atm.model.AccountType;
import atm.model.CurrentAccount;
import atm.model.SavingsAccount;
import atm.model.TransactionType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// LAB EXP 6: packages
// LAB EXP 3: classes and arrays of objects
/**
 * Central bank service managing accounts, account creation, transfers, and admin summary matrices.
 */
public class Bank {
    private final Map<Integer, Account> accounts = new LinkedHashMap<Integer, Account>();

    public synchronized Account createAccount(String holderName, AccountType type, double initialDeposit, int pin)
            throws BankException {
        if (holderName == null || holderName.trim().isEmpty()) {
            throw new InvalidAmountException("Account holder name is required.");
        }
        if (type == null) {
            throw new InvalidAmountException("Account type is required.");
        }
        if (pin < 0 || pin > 9999) {
            throw new InvalidAmountException("PIN must be a 4-digit number.");
        }
        if (Double.isNaN(initialDeposit) || Double.isInfinite(initialDeposit)) {
            throw new InvalidAmountException("Initial deposit must be a valid number.");
        }

        double scaled = initialDeposit * 100.0;
        if (Math.abs(scaled - Math.round(scaled)) > 1e-6) {
            throw new InvalidAmountException("Initial deposit must have at most 2 decimal places.");
        }
        if (initialDeposit > Account.MAX_SINGLE_TRANSACTION) {
            throw new InvalidAmountException(
                    "Initial deposit cannot exceed " + Account.MAX_SINGLE_TRANSACTION + ".");
        }

        // LAB EXP 4: inheritance and runtime polymorphism (referenced as Account)
        Account account;
        if (type == AccountType.SAVINGS) {
            if (initialDeposit < SavingsAccount.MINIMUM_INITIAL_DEPOSIT) {
                throw new InvalidAmountException(
                        "Savings account requires a minimum initial deposit of "
                                + String.format("%.2f", SavingsAccount.MINIMUM_INITIAL_DEPOSIT) + ".");
            }
            account = new SavingsAccount(holderName.trim(), pin, initialDeposit);
        } else {
            if (initialDeposit < CurrentAccount.MINIMUM_INITIAL_DEPOSIT) {
                throw new InvalidAmountException("Initial deposit cannot be negative.");
            }
            account = new CurrentAccount(holderName.trim(), pin, initialDeposit);
        }

        // LAB EXP 10: wrapper classes, autoboxing, unboxing (int autoboxed to Integer key)
        accounts.put(account.getAccountNumber(), account);
        return account;
    }

    public synchronized Account getAccount(int accountNumber) throws AccountNotFoundException {
        Account account = accounts.get(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException("Account " + accountNumber + " not found.");
        }
        return account;
    }

    /**
     * Atomically transfers funds from one account to another.
     * Locks accounts in ascending account-number order to prevent deadlocks.
     */
    public void transfer(int fromAccountNumber, int toAccountNumber, double amount) throws BankException {
        if (fromAccountNumber == toAccountNumber) {
            throw new InvalidAmountException("Cannot transfer to the same account.");
        }

        Account fromAccount = getAccount(fromAccountNumber);
        Account toAccount = getAccount(toAccountNumber);

        Account firstLock = (fromAccount.getAccountNumber() < toAccount.getAccountNumber()) ? fromAccount : toAccount;
        Account secondLock = (fromAccount.getAccountNumber() < toAccount.getAccountNumber()) ? toAccount : fromAccount;

        synchronized (firstLock) {
            synchronized (secondLock) {
                if (toAccount.isLocked()) {
                    throw new AccountLockedException(
                            "Destination account " + toAccount.getAccountNumber() + " is locked.");
                }
                fromAccount.transferOut(amount, toAccount.getAccountNumber());
                toAccount.transferIn(amount, fromAccount.getAccountNumber());
            }
        }
    }

    // LAB EXP 3: classes and arrays of objects
    public synchronized Account[] getAllAccounts() {
        List<Account> list = new ArrayList<Account>(accounts.values());
        Account[] result = new Account[list.size()];
        for (int i = 0; i < list.size(); i++) {
            result[i] = list.get(i);
        }
        return result;
    }

    // LAB EXP 1: 2D array, nested loops
    /**
     * Computes bank-wide transaction totals grouped by [AccountType][TransactionType]
     * by adding each account's 2D matrix with addMatrices().
     */
    public double[][] getBankTotalsMatrix() {
        int rows = AccountType.values().length;
        int cols = TransactionType.values().length;
        double[][] total = new double[rows][cols];

        Account[] allAccounts = getAllAccounts();
        for (int i = 0; i < allAccounts.length; i++) {
            double[][] accountMatrix = allAccounts[i].getTotalsMatrix();
            total = addMatrices(total, accountMatrix);
        }
        return total;
    }

    // LAB EXP 1: 2D array, nested loops
    /**
     * Adds two 2D double matrices element-by-element using nested loops.
     */
    public static double[][] addMatrices(double[][] a, double[][] b) {
        int rows = a.length;
        int cols = a[0].length;
        double[][] sum = new double[rows][cols];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                sum[i][j] = Account.round2(a[i][j] + b[i][j]);
            }
        }
        return sum;
    }
}
