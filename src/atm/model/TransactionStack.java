package atm.model;

// LAB EXP 2: stack
// LAB EXP 3: classes and arrays of objects
/**
 * Fixed-capacity hand-written stack backed by a 1D array of Transaction objects.
 * Stores up to 5 recent transactions; when full, pushing discards the oldest entry.
 */
public class TransactionStack {
    public static final int CAPACITY = 5;

    private final Transaction[] items;
    private int top;

    public TransactionStack() {
        this.items = new Transaction[CAPACITY];
        this.top = -1;
    }

    public boolean isEmpty() {
        return top == -1;
    }

    public boolean isFull() {
        return top == CAPACITY - 1;
    }

    /**
     * Pushes a transaction onto the stack.
     * If the stack is full (overflow), discards the oldest entry at index 0
     * by shifting remaining entries down by one before pushing.
     */
    public void push(Transaction transaction) {
        if (transaction == null) {
            return;
        }
        if (isFull()) {
            for (int i = 0; i < CAPACITY - 1; i++) {
                items[i] = items[i + 1];
            }
            items[CAPACITY - 1] = null;
            top = CAPACITY - 2;
        }
        top++;
        items[top] = transaction;
    }

    /**
     * Removes and returns the newest transaction, or throws on underflow.
     */
    public Transaction pop() {
        if (isEmpty()) {
            throw new IllegalStateException("TransactionStack underflow: stack is empty.");
        }
        Transaction popped = items[top];
        items[top] = null;
        top--;
        return popped;
    }

    /**
     * Returns the newest transaction without removing it, or throws on underflow.
     */
    public Transaction peek() {
        if (isEmpty()) {
            throw new IllegalStateException("TransactionStack underflow: stack is empty.");
        }
        return items[top];
    }

    /**
     * Returns stored transactions ordered newest first (from top down to 0).
     */
    public Transaction[] display() {
        if (isEmpty()) {
            return new Transaction[0];
        }
        int count = top + 1;
        Transaction[] result = new Transaction[count];
        for (int i = 0; i < count; i++) {
            result[i] = items[top - i];
        }
        return result;
    }
}
