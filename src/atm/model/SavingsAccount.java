package atm.model;

import atm.exception.BankException;
import atm.exception.InsufficientFundsException;

// LAB EXP 4: inheritance and runtime polymorphism
// LAB EXP 5: interface
/**
 * Savings account enforcing a minimum balance of 500.00 and earning 4% simple annual interest.
 */
public class SavingsAccount extends Account {
    public static final double MINIMUM_BALANCE = 500.00;
    public static final double MINIMUM_INITIAL_DEPOSIT = 1000.00;
    public static final double ANNUAL_INTEREST_RATE = 0.04;

    public SavingsAccount(String holderName, int pin, double initialDeposit) {
        super(holderName, pin, initialDeposit, AccountType.SAVINGS);
    }

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public synchronized void withdraw(double amount) throws BankException {
        executeWithdraw(amount, TransactionType.WITHDRAW, "ATM Withdrawal");
    }

    @Override
    protected void validateWithdrawalBalance(double amount) throws InsufficientFundsException {
        if (round2(getBalance() - amount) < MINIMUM_BALANCE) {
            throw new InsufficientFundsException(
                    "Insufficient funds: Savings account must maintain a minimum balance of "
                            + String.format("%.2f", MINIMUM_BALANCE));
        }
    }

    // LAB EXP 4: inheritance and runtime polymorphism
    @Override
    public synchronized double calculateInterest(int months) {
        if (months <= 0 || getBalance() <= 0) {
            return 0.0;
        }
        double interest = getBalance() * ANNUAL_INTEREST_RATE * months / 12.0;
        return round2(interest);
    }
}
