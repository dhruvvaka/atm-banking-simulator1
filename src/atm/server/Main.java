package atm.server;

import atm.exception.BankException;
import atm.model.AccountType;
import atm.service.AuthService;
import atm.service.Bank;
import atm.service.ConcurrencyDemo;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

// LAB EXP 6: packages
/**
 * Application entry point: seeds demo accounts and starts the embedded JDK HttpServer on port 8080.
 */
public class Main {
    public static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        Bank bank = new Bank();
        seedDemoAccounts(bank);

        AuthService authService = new AuthService(bank);
        ConcurrencyDemo concurrencyDemo = new ConcurrencyDemo();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/", new ApiHandler(bank, authService, concurrencyDemo));
        server.createContext("/", new StaticHandler("frontend"));
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("ATM Banking Simulator running at http://localhost:" + PORT);
        System.out.println("Seeded Savings Account: 1001 (PIN: 1234)");
        System.out.println("Seeded Current Account: 1002 (PIN: 4321)");
    }

    private static void seedDemoAccounts(Bank bank) {
        try {
            bank.createAccount("Alice Sharma", AccountType.SAVINGS, 5000.00, 1234);
            bank.createAccount("Bob Verma", AccountType.CURRENT, 2000.00, 4321);
        } catch (BankException e) {
            System.err.println("Failed to seed demo accounts: " + e.getMessage());
        }
    }
}
