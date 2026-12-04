package atm.model;

// LAB EXP 5: interface
/**
 * Contract for accounts that can compute interest for a given duration in months.
 */
public interface Interestable {
    double calculateInterest(int months);
}
