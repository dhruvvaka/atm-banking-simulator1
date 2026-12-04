# ATM Banking Simulator

**Design and Implementation of a Web-Based ATM Banking Simulator with a Java Backend Using Object-Oriented Concepts, Custom Exception Handling, and Multithreading**

A pure-JDK web-based ATM Banking Simulator built for the VTU 3rd Semester Java Lab Micro Project. It demonstrates all 10 Java lab experiments without any external libraries, frameworks, or databases.

---

## Prerequisites

- Java Development Kit (JDK) 11 or higher (tested on JDK 25)
- A modern browser (Chrome or Edge)

No Maven, Gradle, npm, or external JARs are required.

---

## Compile and Run

Open a terminal inside the `atm-banking-simulator` folder.

### Compile (one command)

**Windows (PowerShell):**
```powershell
New-Item -ItemType Directory -Force out | Out-Null; javac --release 11 -d out src\atm\exception\*.java src\atm\model\*.java src\atm\util\*.java src\atm\service\*.java src\atm\server\*.java
```

**Linux / macOS / Git Bash:**
```bash
mkdir -p out && javac --release 11 -d out src/atm/exception/*.java src/atm/model/*.java src/atm/util/*.java src/atm/service/*.java src/atm/server/*.java
```

### Run (one command)

```bash
java -cp out atm.server.Main
```

Then open **http://localhost:8080** in your browser.

---

## Seeded Demo Accounts

Two accounts are automatically seeded at startup so you can test immediately:

| Account Number | Holder Name | Type | Initial Balance | PIN |
|---|---|---|---|---|
| `1001` | Alice Sharma | `SAVINGS` | `5000.00` | `1234` |
| `1002` | Bob Verma | `CURRENT` | `2000.00` | `4321` |

---

## Project Structure

```
atm-banking-simulator/
├── README.md
├── TESTING.md
├── src/
│   └── atm/
│       ├── model/          (Account hierarchy, Transaction, TransactionStack, enums, interfaces)
│       ├── exception/      (BankException and custom subclasses)
│       ├── service/        (Bank, AuthService, ConcurrencyDemo)
│       ├── server/         (Main, ApiHandler, StaticHandler)
│       └── util/           (JsonUtil, InputParser)
├── frontend/
│   ├── index.html          (Login and Create Account)
│   ├── dashboard.html      (Balance, Deposit, Withdraw, Transfer, Interest, Mini Statement)
│   ├── demo.html           (Multithreading race condition demo)
│   ├── admin.html          (Admin accounts table and 2D totals matrix)
│   ├── style.css
│   └── app.js
└── out/                    (Compiled .class files)
```

---

## Lab Experiment Mapping (Viva Quick Reference)

Every concept is tagged in the source code with `// LAB EXP <n>: <concept>`.

| Exp | Lab Program | Concept Demonstrated | Where to Find It |
|---|---|---|---|
| 1 | Matrix addition | 2D array `double[][] totals` and `addMatrices()` with nested `for` loops | `src/atm/service/Bank.java`, `src/atm/model/Account.java` |
| 2 | Stack | Hand-written fixed-size stack (`push`, `pop`, `peek`, `isEmpty`, `isFull`, `display`, overflow/underflow) | `src/atm/model/TransactionStack.java` |
| 3 | Student records | Classes, objects, `Transaction[]` inside stack, `Account[]` bank store | `src/atm/model/Account.java`, `Transaction.java`, `TransactionStack.java`, `src/atm/service/Bank.java` |
| 4 | Shape hierarchy | Abstract `Account`, subclasses `SavingsAccount` and `CurrentAccount`, overriding `withdraw()` and `calculateInterest()` | `src/atm/model/Account.java`, `SavingsAccount.java`, `CurrentAccount.java`, `src/atm/server/ApiHandler.java` |
| 5 | Resizable rectangle | Interfaces `Transactable` and `Interestable` implemented by `Account` | `src/atm/model/Transactable.java`, `Interestable.java`, `Account.java` |
| 6 | Custom package | Multi-package layout (`atm.model`, `atm.exception`, `atm.service`, `atm.server`, `atm.util`) | `Account.java`, `BankException.java`, `Bank.java`, `Main.java`, `JsonUtil.java` |
| 7 | DivisionByZero | Custom exception hierarchy (`BankException` + 5 subclasses) with `try / catch / throw / finally` | `src/atm/exception/*.java`, `src/atm/server/ApiHandler.java` |
| 8 | Concurrent threads | `WithdrawThread extends Thread`, `super(name)`, `start()`, `join()`, `synchronized withdraw()` vs `withdrawUnsafe()` | `src/atm/service/ConcurrencyDemo.java`, `src/atm/model/Account.java` |
| 9 | Department selection | `AccountType` and `TransactionType` enums, `AccountType.valueOf()` | `src/atm/model/AccountType.java`, `TransactionType.java`, `src/atm/util/InputParser.java` |
| 10 | Marks calculation | Wrapper classes (`Integer.parseInt`, `Integer.valueOf`, `Double.parseDouble`), autoboxing, unboxing | `src/atm/util/InputParser.java`, `src/atm/service/Bank.java`, `src/atm/service/AuthService.java` |

---

## Assumptions

- Amounts with more than 2 decimal places (such as `10.123`) are rejected with `InvalidAmountException` (HTTP 400). Arithmetic results are rounded to 2 decimal places.
- `initialDeposit` allows `0.00` for `CURRENT` accounts, whereas `deposit()` requires a strictly positive amount (`> 0`).
- Temporary demo accounts created in `ConcurrencyDemo` use negative account numbers (`-1`, `-2`) and are not added to `Bank`, so registered customer account numbers remain sequential starting from `1001`.
- The `Authorization` header accepts either a raw session token or `Bearer <token>`.
- `POST /api/accounts` returns HTTP `201 Created`; all other successful API calls return HTTP `200 OK`.

---

## Known Limitations

- Amounts use `double`, so rounding errors are possible in theory. Production banking software would use `BigDecimal` or integer paise.
- PINs are stored and compared as plain text.
- Authentication is simplified (random session tokens, no expiry).
- Data lives in memory only and is lost on restart.
- The admin page has no login.
