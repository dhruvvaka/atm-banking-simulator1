package atm.model;

// LAB EXP 3: classes and arrays of objects
/**
 * Represents a single completed banking transaction.
 */
public class Transaction {
    private final TransactionType type;
    private final double amount;
    private final double balanceAfter;
    private final String time;
    private final String description;

    public Transaction(TransactionType type, double amount, double balanceAfter, String time, String description) {
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.time = time;
        this.description = description;
    }

    public TransactionType getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public String getTime() {
        return time;
    }

    public String getDescription() {
        return description;
    }
}
