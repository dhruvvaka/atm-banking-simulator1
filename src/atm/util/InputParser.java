package atm.util;

import atm.exception.InvalidAmountException;
import atm.model.AccountType;
import java.util.ArrayList;

// LAB EXP 10: wrapper classes, autoboxing, unboxing
/**
 * Converts string request inputs into primitive and enum types using Java wrapper classes.
 */
public final class InputParser {
    private InputParser() {
    }

    public static String parseRequiredString(String raw, String fieldName) throws InvalidAmountException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidAmountException(fieldName + " is required.");
        }
        return raw.trim();
    }

    // LAB EXP 10: wrapper classes, autoboxing, unboxing
    public static int parsePositiveInt(String raw, String fieldName) throws InvalidAmountException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidAmountException(fieldName + " is required.");
        }
        try {
            Integer boxed = Integer.valueOf(raw.trim());
            int value = boxed; // unboxing Integer -> int
            if (value <= 0) {
                throw new InvalidAmountException(fieldName + " must be a positive integer.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidAmountException("Invalid " + fieldName + ": must be a whole number.");
        }
    }

    // LAB EXP 10: wrapper classes, autoboxing, unboxing
    public static int parsePin(String raw) throws InvalidAmountException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidAmountException("PIN is required.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() != 4) {
            throw new InvalidAmountException("PIN must be exactly 4 digits.");
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (!Character.isDigit(trimmed.charAt(i))) {
                throw new InvalidAmountException("PIN must contain digits only.");
            }
        }
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new InvalidAmountException("Invalid PIN format.");
        }
    }

    // LAB EXP 10: wrapper classes, autoboxing, unboxing
    public static double parseAmount(String raw, String fieldName) throws InvalidAmountException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidAmountException(fieldName + " is required.");
        }
        try {
            double parsed = Double.parseDouble(raw.trim());
            // Autoboxing and unboxing demonstration using ArrayList<Double>
            ArrayList<Double> boxDemo = new ArrayList<Double>();
            boxDemo.add(parsed); // autoboxing double -> Double
            double value = boxDemo.get(0); // unboxing Double -> double

            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new InvalidAmountException("Invalid " + fieldName + ": must be a finite number.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidAmountException("Invalid " + fieldName + ": '" + raw.trim() + "' is not a valid number.");
        }
    }

    // LAB EXP 9: enum
    public static AccountType parseAccountType(String raw) throws InvalidAmountException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidAmountException("Account type is required.");
        }
        try {
            return AccountType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidAmountException("Invalid account type '" + raw.trim() + "'. Must be SAVINGS or CURRENT.");
        }
    }
}
