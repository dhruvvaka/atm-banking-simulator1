package atm.model;

import atm.exception.AccountLockedException;
import atm.exception.BankException;
import atm.exception.InsufficientFundsException;
import atm.exception.InvalidAmountException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// LAB EXP 6: packages
// LAB EXP 3: classes and arrays of objects
// LAB EXP 4: inheritance and runtime polymorphism
// LAB EXP 5: interface
/**
 * Abstract base class representing a bank account.
 * Subclasses override withdraw() and calculateInterest() with account-specific rules.
 */
public abstract class Account implements Transactable, Interestable {
    public static final double MAX_SINGLE_TRANSACTION = 100000.00;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static int nextAccountNumber = 1001;

    private final int accountNumber;
    private final String holderName;
    private final int pin;
    private double balance;
    private final AccountType type;
    private int failedAttempts;
    private boolean locked;
    private final TransactionStack history;
    private final double[] transactionTypeTotals;

    public Account(String holderName, int pin, double initialDeposit, AccountType type) {
        this.accountNumber = generateAccountNumber();
        this.holderName = holderName;
        this.pin = pin;
        this.balance = round2(initialDeposit);
        this.type = type;
        this.failedAttempts = 0;
        this.locked = false;
        this.history = new TransactionStack();
        this.transactionTypeTotals = new double[TransactionType.values().length];

        if (this.balance > 0) {
            recordTransaction(TransactionType.DEPOSIT, this.balance, "Initial deposit");
        }
    }

    /**
     * Protected constructor for temporary demo accounts not registered in the bank.
     */
    protected Account(int customAccountNumber, String holderName, int pin, double initialBalance, AccountType type) {
        this.accountNumber = customAccountNumber;
        this.holderName = holderName;
        this.pin = pin;
        this.balance = round2(initialBalance);
        this.type = type;
        this.failedAttempts = 0;
        this.locked = false;
        this.history = new TransactionStack();
        this.transactionTypeTotals = new double[TransactionType.values().length];
    }

    private static synchronized int generateAccountNumber() {
        int assigned = nextAccountNumber;
        nextAccountNumber++;
        return assigned;
    }

    public int getAccountNumber() {
        return accountNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public int getPin() {
        return pin;
    }

    @Override
    public synchronized double getBalance() {
        return balance;
    }

    public AccountType getType() {
        return type;
    }

    public synchronized int getFailedAttempts() {
        return failedAttempts;
    }

    public synchronized void incrementFailedAttempts() {
        this.failedAttempts++;
    }

    public synchronized void resetFailedAttempts() {
        this.failedAttempts = 0;
    }

    public synchronized boolean isLocked() {
        return locked;
    }

    public synchronized void setLocked(boolean locked) {
        this.locked = locked;
    }

    public synchronized Transaction[] getMiniStatement() {
        return history.display();
    }

    @Override
    public synchronized void deposit(double amount) throws BankException {
        executeDeposit(amount, TransactionType.DEPOSIT, "ATM Deposit");
    }

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public abstract void withdraw(double amount) throws BankException;

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public abstract double calculateInterest(int months);

    /**
     * Subclass hook enforcing minimum balance or overdraft rules on withdrawals.
     */
    protected abstract void validateWithdrawalBalance(double amount) throws InsufficientFundsException;

    public synchronized void transferOut(double amount, int toAccountNumber) throws BankException {
        executeWithdraw(amount, TransactionType.TRANSFER_OUT, "Transfer to #" + toAccountNumber);
    }

    public synchronized void transferIn(double amount, int fromAccountNumber) throws BankException {
        executeDeposit(amount, TransactionType.TRANSFER_IN, "Transfer from #" + fromAccountNumber);
    }

    protected synchronized void executeDeposit(double amount, TransactionType txType, String description)
            throws BankException {
        if (locked) {
            throw new AccountLockedException("Account " + accountNumber + " is locked.");
        }
        double validAmount = validateAmount(amount);
        this.balance = round2(this.balance + validAmount);
        recordTransaction(txType, validAmount, description);
    }

    protected synchronized void executeWithdraw(double amount, TransactionType txType, String description)
            throws BankException {
        if (locked) {
            throw new AccountLockedException("Account " + accountNumber + " is locked.");
        }
        double validAmount = validateAmount(amount);
        validateWithdrawalBalance(validAmount);
        this.balance = round2(this.balance - validAmount);
        recordTransaction(txType, validAmount, description);
    }

    /**
     * INTENTIONALLY BROKEN: unsynchronized withdrawal used ONLY by ConcurrencyDemo
     * to demonstrate a lost-update race condition across concurrent threads.
     */
    public void withdrawUnsafe(double amount) {
        double current = this.balance;
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        this.balance = round2(current - amount);
    }

    public static double validateAmount(double amount) throws InvalidAmountException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        if (amount > MAX_SINGLE_TRANSACTION) {
            throw new InvalidAmountException("Amount cannot exceed " + MAX_SINGLE_TRANSACTION + " per transaction.");
        }
        double scaled = amount * 100.0;
        if (Math.abs(scaled - Math.round(scaled)) > 1e-6) {
            throw new InvalidAmountException("Amount must have at most 2 decimal places.");
        }
        return round2(amount);
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void recordTransaction(TransactionType txType, double amount, String description) {
        String timestamp = LocalDateTime.now().format(TIME_FORMATTER);
        Transaction tx = new Transaction(txType, amount, this.balance, timestamp, description);
        history.push(tx);
        transactionTypeTotals[txType.ordinal()] = round2(transactionTypeTotals[txType.ordinal()] + amount);
    }

    /**
     * Returns a 2D matrix [AccountType][TransactionType] containing this account's transaction totals.
     */
    public synchronized double[][] getTotalsMatrix() {
        int rows = AccountType.values().length;
        int cols = TransactionType.values().length;
        double[][] matrix = new double[rows][cols];
        int row = this.type.ordinal();
        for (int col = 0; col < cols; col++) {
            matrix[row][col] = transactionTypeTotals[col];
        }
        return matrix;
    }
}
