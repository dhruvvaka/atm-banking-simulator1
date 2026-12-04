package atm.model;

import atm.exception.BankException;
import atm.exception.InsufficientFundsException;

// LAB EXP 4: inheritance and runtime polymorphism
// LAB EXP 5: interface
/**
 * Current account allowing an overdraft up to 5000.00 and earning 0% interest.
 */
public class CurrentAccount extends Account {
    public static final double OVERDRAFT_LIMIT = 5000.00;
    public static final double MINIMUM_INITIAL_DEPOSIT = 0.00;

    public CurrentAccount(String holderName, int pin, double initialDeposit) {
        super(holderName, pin, initialDeposit, AccountType.CURRENT);
    }

    /**
     * Constructor for temporary demo accounts that are not registered in the bank.
     */
    public CurrentAccount(int customAccountNumber, String holderName, int pin, double initialBalance) {
        super(customAccountNumber, holderName, pin, initialBalance, AccountType.CURRENT);
    }

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public synchronized void withdraw(double amount) throws BankException {
        executeWithdraw(amount, TransactionType.WITHDRAW, "ATM Withdrawal");
    }

    @Override
    protected void validateWithdrawalBalance(double amount) throws InsufficientFundsException {
        if (round2(getBalance() - amount) < -OVERDRAFT_LIMIT) {
            throw new InsufficientFundsException(
                    "Insufficient funds: Current account overdraft limit of "
                            + String.format("%.2f", OVERDRAFT_LIMIT) + " exceeded.");
        }
    }

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public double calculateInterest(int months) {
        return 0.0;
    }
}
