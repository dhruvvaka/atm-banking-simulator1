package atm.server;

import atm.exception.BankException;
import atm.exception.InvalidAmountException;
import atm.model.Account;
import atm.model.AccountType;
import atm.model.Transaction;
import atm.model.TransactionType;
import atm.service.AuthService;
import atm.service.Bank;
import atm.service.ConcurrencyDemo;
import atm.util.InputParser;
import atm.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

// LAB EXP 7: custom exception
/**
 * Handles all /api/* HTTP requests, mapping BankException errors to HTTP status codes
 * and logging every request outcome in a finally block.
 */
public class ApiHandler implements HttpHandler {
    private final Bank bank;
    private final AuthService authService;
    private final ConcurrencyDemo concurrencyDemo;

    public ApiHandler(Bank bank, AuthService authService, ConcurrencyDemo concurrencyDemo) {
        this.bank = bank;
        this.authService = authService;
        this.concurrencyDemo = concurrencyDemo;
    }

    // LAB EXP 7: custom exception (try / catch / throw / finally)
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        int statusCode = 500;
        String responseBody = JsonUtil.errorJson("Internal server error.");
        String outcome = "error";

        try {
            if ("POST".equalsIgnoreCase(method) && "/api/accounts".equals(path)) {
                responseBody = handleCreateAccount(exchange);
                statusCode = 201;
                outcome = "created";
            } else if ("POST".equalsIgnoreCase(method) && "/api/login".equals(path)) {
                responseBody = handleLogin(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("GET".equalsIgnoreCase(method) && "/api/balance".equals(path)) {
                responseBody = handleBalance(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("POST".equalsIgnoreCase(method) && "/api/deposit".equals(path)) {
                responseBody = handleDeposit(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("POST".equalsIgnoreCase(method) && "/api/withdraw".equals(path)) {
                responseBody = handleWithdraw(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("POST".equalsIgnoreCase(method) && "/api/transfer".equals(path)) {
                responseBody = handleTransfer(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("GET".equalsIgnoreCase(method) && "/api/statement".equals(path)) {
                responseBody = handleStatement(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("GET".equalsIgnoreCase(method) && "/api/interest".equals(path)) {
                responseBody = handleInterest(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("POST".equalsIgnoreCase(method) && "/api/demo/concurrent".equals(path)) {
                responseBody = handleConcurrentDemo(exchange);
                statusCode = 200;
                outcome = "ok";
            } else if ("GET".equalsIgnoreCase(method) && "/api/admin/summary".equals(path)) {
                responseBody = handleAdminSummary();
                statusCode = 200;
                outcome = "ok";
            } else {
                statusCode = 404;
                responseBody = JsonUtil.errorJson("API endpoint not found: " + method + " " + path);
                outcome = "not_found";
            }
        } catch (BankException e) {
            statusCode = e.getStatusCode();
            responseBody = JsonUtil.errorJson(e.getMessage());
            outcome = "failed: " + e.getMessage();
        } catch (Exception e) {
            statusCode = 500;
            responseBody = JsonUtil.errorJson("Unexpected server error.");
            outcome = "error: " + e.getMessage();
        } finally {
            System.out.println("[API] " + method + " " + path + " -> " + statusCode + " (" + outcome + ")");
            sendJson(exchange, statusCode, responseBody);
        }
    }

    private String handleCreateAccount(HttpExchange exchange) throws IOException, BankException {
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        String name = InputParser.parseRequiredString(body.get("name"), "Holder name");
        AccountType type = InputParser.parseAccountType(body.get("type"));
        double initialDeposit = InputParser.parseAmount(body.get("initialDeposit"), "Initial deposit");
        int pin = InputParser.parsePin(body.get("pin"));

        Account created = bank.createAccount(name, type, initialDeposit, pin);
        return "{"
                + "\"accountNumber\": " + created.getAccountNumber() + ", "
                + "\"message\": " + JsonUtil.quote("Account created successfully.")
                + "}";
    }

    private String handleLogin(HttpExchange exchange) throws IOException, BankException {
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        int accountNumber = InputParser.parsePositiveInt(body.get("accountNumber"), "Account number");
        int pin = InputParser.parsePin(body.get("pin"));

        String token = authService.login(accountNumber, pin);
        return "{"
                + "\"token\": " + JsonUtil.quote(token) + ", "
                + "\"accountNumber\": " + accountNumber
                + "}";
    }

    private String handleBalance(HttpExchange exchange) throws BankException {
        Account account = authenticate(exchange);
        return "{"
                + "\"accountNumber\": " + account.getAccountNumber() + ", "
                + "\"balance\": " + JsonUtil.formatAmount(account.getBalance()) + ", "
                + "\"type\": " + JsonUtil.quote(account.getType().name()) + ", "
                + "\"name\": " + JsonUtil.quote(account.getHolderName())
                + "}";
    }

    private String handleDeposit(HttpExchange exchange) throws IOException, BankException {
        Account account = authenticate(exchange);
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        double amount = InputParser.parseAmount(body.get("amount"), "Amount");

        account.deposit(amount);
        return "{\"balance\": " + JsonUtil.formatAmount(account.getBalance()) + "}";
    }

    private String handleWithdraw(HttpExchange exchange) throws IOException, BankException {
        Account account = authenticate(exchange);
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        double amount = InputParser.parseAmount(body.get("amount"), "Amount");

        // LAB EXP 4: inheritance and runtime polymorphism (calls overridden withdraw on Account ref)
        account.withdraw(amount);
        return "{\"balance\": " + JsonUtil.formatAmount(account.getBalance()) + "}";
    }

    private String handleTransfer(HttpExchange exchange) throws IOException, BankException {
        Account account = authenticate(exchange);
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        int toAccount = InputParser.parsePositiveInt(body.get("toAccount"), "Destination account");
        double amount = InputParser.parseAmount(body.get("amount"), "Amount");

        bank.transfer(account.getAccountNumber(), toAccount, amount);
        return "{\"balance\": " + JsonUtil.formatAmount(account.getBalance()) + "}";
    }

    private String handleStatement(HttpExchange exchange) throws BankException {
        Account account = authenticate(exchange);
        Transaction[] entries = account.getMiniStatement();

        StringBuilder sb = new StringBuilder();
        sb.append("{\"transactions\": [");
        for (int i = 0; i < entries.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            Transaction tx = entries[i];
            sb.append("{")
                    .append("\"type\": ").append(JsonUtil.quote(tx.getType().name())).append(", ")
                    .append("\"amount\": ").append(JsonUtil.formatAmount(tx.getAmount())).append(", ")
                    .append("\"balance\": ").append(JsonUtil.formatAmount(tx.getBalanceAfter())).append(", ")
                    .append("\"time\": ").append(JsonUtil.quote(tx.getTime())).append(", ")
                    .append("\"description\": ").append(JsonUtil.quote(tx.getDescription()))
                    .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private String handleInterest(HttpExchange exchange) throws BankException {
        Account account = authenticate(exchange);
        String monthsRaw = getQueryParam(exchange.getRequestURI().getRawQuery(), "months");
        int months = InputParser.parsePositiveInt(monthsRaw, "months");

        // LAB EXP 4: inheritance and runtime polymorphism
        double interest = account.calculateInterest(months);
        return "{"
                + "\"interest\": " + JsonUtil.formatAmount(interest) + ", "
                + "\"months\": " + months
                + "}";
    }

    private String handleConcurrentDemo(HttpExchange exchange) throws IOException, BankException {
        String rawBody = readBody(exchange);
        int threads = ConcurrencyDemo.DEFAULT_THREADS;
        double amount = ConcurrencyDemo.DEFAULT_AMOUNT;

        if (rawBody != null && !rawBody.trim().isEmpty()) {
            Map<String, String> body = JsonUtil.parseFlatObject(rawBody);
            String threadsRaw = body.get("threads");
            if (threadsRaw != null && !threadsRaw.trim().isEmpty()) {
                threads = InputParser.parsePositiveInt(threadsRaw, "threads");
            }
            String amountRaw = body.get("amount");
            if (amountRaw != null && !amountRaw.trim().isEmpty()) {
                amount = InputParser.parseAmount(amountRaw, "amount");
            }
        }

        ConcurrencyDemo.DemoResult result = concurrencyDemo.runDemo(threads, amount);
        return "{"
                + "\"expected\": " + JsonUtil.formatAmount(result.getExpected()) + ", "
                + "\"unsafeResult\": " + JsonUtil.formatAmount(result.getUnsafeResult()) + ", "
                + "\"safeResult\": " + JsonUtil.formatAmount(result.getSafeResult()) + ", "
                + "\"threads\": " + result.getThreads() + ", "
                + "\"amount\": " + JsonUtil.formatAmount(result.getAmount()) + ", "
                + "\"initialBalance\": " + JsonUtil.formatAmount(result.getInitialBalance()) + ", "
                + "\"unsafeTimeMs\": " + result.getUnsafeTimeMs() + ", "
                + "\"safeTimeMs\": " + result.getSafeTimeMs()
                + "}";
    }

    private String handleAdminSummary() {
        Account[] accounts = bank.getAllAccounts();
        double[][] totals = bank.getBankTotalsMatrix();
        AccountType[] accountTypes = AccountType.values();
        TransactionType[] transactionTypes = TransactionType.values();

        StringBuilder sb = new StringBuilder();
        sb.append("{\"accounts\": [");
        for (int i = 0; i < accounts.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            Account acc = accounts[i];
            sb.append("{")
                    .append("\"accountNumber\": ").append(acc.getAccountNumber()).append(", ")
                    .append("\"name\": ").append(JsonUtil.quote(acc.getHolderName())).append(", ")
                    .append("\"type\": ").append(JsonUtil.quote(acc.getType().name())).append(", ")
                    .append("\"balance\": ").append(JsonUtil.formatAmount(acc.getBalance())).append(", ")
                    .append("\"locked\": ").append(acc.isLocked())
                    .append("}");
        }
        sb.append("], ");

        sb.append("\"accountTypes\": [");
        for (int i = 0; i < accountTypes.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(JsonUtil.quote(accountTypes[i].name()));
        }
        sb.append("], ");

        sb.append("\"transactionTypes\": [");
        for (int i = 0; i < transactionTypes.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(JsonUtil.quote(transactionTypes[i].name()));
        }
        sb.append("], ");

        sb.append("\"totals\": [");
        for (int i = 0; i < totals.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("[");
            for (int j = 0; j < totals[i].length; j++) {
                if (j > 0) {
                    sb.append(", ");
                }
                sb.append(JsonUtil.formatAmount(totals[i][j]));
            }
            sb.append("]");
        }
        sb.append("]}");
        return sb.toString();
    }

    private Account authenticate(HttpExchange exchange) throws BankException {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        return authService.authenticate(authHeader);
    }

    private String readBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[1024];
        int bytesRead;
        while ((bytesRead = in.read(chunk)) != -1) {
            buffer.write(chunk, 0, bytesRead);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private String getQueryParam(String rawQuery, String key) throws InvalidAmountException {
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            throw new InvalidAmountException("Query parameter '" + key + "' is required.");
        }
        String[] pairs = rawQuery.split("&");
        for (int i = 0; i < pairs.length; i++) {
            int eq = pairs[i].indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pairs[i].substring(0, eq), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pairs[i].substring(eq + 1), StandardCharsets.UTF_8);
                if (key.equals(k)) {
                    return v;
                }
            }
        }
        throw new InvalidAmountException("Query parameter '" + key + "' is required.");
    }

    private void sendJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
    }
}
