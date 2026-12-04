package atm.service;

import atm.exception.BankException;
import atm.exception.InvalidAmountException;
import atm.model.Account;
import atm.model.CurrentAccount;

// LAB EXP 8: multithreading
/**
 * Demonstrates a race condition on concurrent withdrawals and how synchronization fixes it.
 */
public class ConcurrencyDemo {
    public static final int DEFAULT_THREADS = 100;
    public static final int MAX_THREADS = 200;
    public static final double DEFAULT_AMOUNT = 100.0;

    // LAB EXP 8: multithreading
    /**
     * Worker thread extending Thread to perform either an unsynchronized or synchronized withdrawal.
     */
    public static class WithdrawThread extends Thread {
        private final Account account;
        private final double amount;
        private final boolean unsafe;

        public WithdrawThread(String name, Account account, double amount, boolean unsafe) {
            super(name);
            this.account = account;
            this.amount = amount;
            this.unsafe = unsafe;
        }

        @Override
        public void run() {
            if (unsafe) {
                account.withdrawUnsafe(amount);
            } else {
                try {
                    account.withdraw(amount);
                } catch (BankException e) {
                    // Demo accounts are funded with threads * amount so valid runs should not fail.
                }
            }
        }
    }

    /**
     * Holds the comparison results of the unsafe vs. safe concurrent runs.
     */
    public static class DemoResult {
        private final int threads;
        private final double amount;
        private final double initialBalance;
        private final double expected;
        private final double unsafeResult;
        private final double safeResult;
        private final long unsafeTimeMs;
        private final long safeTimeMs;

        public DemoResult(
                int threads,
                double amount,
                double initialBalance,
                double expected,
                double unsafeResult,
                double safeResult,
                long unsafeTimeMs,
                long safeTimeMs) {
            this.threads = threads;
            this.amount = amount;
            this.initialBalance = initialBalance;
            this.expected = expected;
            this.unsafeResult = unsafeResult;
            this.safeResult = safeResult;
            this.unsafeTimeMs = unsafeTimeMs;
            this.safeTimeMs = safeTimeMs;
        }

        public int getThreads() {
            return threads;
        }

        public double getAmount() {
            return amount;
        }

        public double getInitialBalance() {
            return initialBalance;
        }

        public double getExpected() {
            return expected;
        }

        public double getUnsafeResult() {
            return unsafeResult;
        }

        public double getSafeResult() {
            return safeResult;
        }

        public long getUnsafeTimeMs() {
            return unsafeTimeMs;
        }

        public long getSafeTimeMs() {
            return safeTimeMs;
        }
    }

    public DemoResult runDemo(int threads, double amount) throws BankException {
        if (threads < 1 || threads > MAX_THREADS) {
            throw new InvalidAmountException("Threads must be between 1 and " + MAX_THREADS + ".");
        }
        Account.validateAmount(amount);

        double initialBalance = Account.round2(threads * amount);

        // Temporary demo accounts are not registered in Bank and are discarded after the run.
        Account unsafeAccount = new CurrentAccount(-1, "Demo Unsafe", 1234, initialBalance);
        Account safeAccount = new CurrentAccount(-2, "Demo Safe", 1234, initialBalance);

        long unsafeTimeMs = executeBatch(unsafeAccount, threads, amount, true);
        long safeTimeMs = executeBatch(safeAccount, threads, amount, false);

        return new DemoResult(
                threads,
                amount,
                initialBalance,
                0.0,
                unsafeAccount.getBalance(),
                safeAccount.getBalance(),
                unsafeTimeMs,
                safeTimeMs);
    }

    private long executeBatch(Account account, int threads, double amount, boolean unsafe) {
        WithdrawThread[] workers = new WithdrawThread[threads];
        String prefix = unsafe ? "UnsafeWorker-" : "SafeWorker-";

        for (int i = 0; i < threads; i++) {
            workers[i] = new WithdrawThread(prefix + (i + 1), account, amount, unsafe);
        }

        long startNs = System.nanoTime();
        for (int i = 0; i < threads; i++) {
            workers[i].start();
        }
        for (int i = 0; i < threads; i++) {
            try {
                workers[i].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        long elapsedNs = System.nanoTime() - startNs;
        return Math.max(1L, elapsedNs / 1_000_000L);
    }
}
