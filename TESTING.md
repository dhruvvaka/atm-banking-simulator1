# API Testing Guide (`curl`)

Start the server first:

```bash
java -cp out atm.server.Main
```

> **Note for Windows PowerShell 5.1:** PowerShell strips inner double quotes when passing inline JSON strings directly to `curl.exe`. Either run these in Git Bash / CMD (with escaped quotes) or pipe JSON via stdin in PowerShell:
> `'{"accountNumber":1001,"pin":"1234"}' | curl.exe -s -X POST http://localhost:8080/api/login -H "Content-Type: application/json" --data-binary "@-"`

---

## 1. Create Account (`POST /api/accounts`)

### Savings below minimum initial deposit (expect `400`)
```bash
curl -i -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"name":"Low Savings","type":"SAVINGS","initialDeposit":500,"pin":"1111"}'
```
Expected (`400 Bad Request`):
```json
{"error": "Savings account requires a minimum initial deposit of 1000.00."}
```

### Valid Savings account (expect `201`)
```bash
curl -i -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"name":"Riya Patel","type":"SAVINGS","initialDeposit":1500,"pin":"5678"}'
```
Expected (`201 Created`):
```json
{"accountNumber": 1003, "message": "Account created successfully."}
```

### Valid Current account with `0` initial deposit (expect `201`)
```bash
curl -i -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"name":"Kiran Rao","type":"CURRENT","initialDeposit":0,"pin":"2468"}'
```
Expected (`201 Created`):
```json
{"accountNumber": 1004, "message": "Account created successfully."}
```

---

## 2. Login and 3-Attempt Lockout (`POST /api/login`)

### Wrong PIN 3 consecutive times on account `1001`
```bash
curl -i -X POST http://localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":1001,"pin":"9999"}'
```
- Attempt 1 (`401`): `{"error": "Invalid PIN. 2 attempt(s) remaining."}`
- Attempt 2 (`401`): `{"error": "Invalid PIN. 1 attempt(s) remaining."}`
- Attempt 3 (`403`): `{"error": "Account 1001 has been locked after 3 consecutive wrong PIN attempts."}`
- Attempt 4 even with correct PIN `1234` (`403`): `{"error": "Account 1001 is locked due to 3 consecutive wrong PIN attempts."}`

### Valid login on account `1003`
```bash
curl -s -X POST http://localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":1003,"pin":"5678"}'
```
Expected (`200 OK`):
```json
{"token": "<uuid-token>", "accountNumber": 1003}
```
Save the returned token in `TOKEN` for the authenticated endpoints below.

---

## 3. Balance Enquiry (`GET /api/balance`)

```bash
curl -i http://localhost:8080/api/balance -H "Authorization: <TOKEN>"
```
Expected (`200 OK`):
```json
{"accountNumber": 1003, "balance": 1500.00, "type": "SAVINGS", "name": "Riya Patel"}
```

---

## 4. Deposit (`POST /api/deposit`)

### Valid deposit
```bash
curl -i -X POST http://localhost:8080/api/deposit \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"amount":250}'
```
Expected (`200 OK`): `{"balance": 1750.00}`

### Non-numeric amount `"abc"` (expect `400`)
```bash
curl -i -X POST http://localhost:8080/api/deposit \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"amount":"abc"}'
```
Expected (`400 Bad Request`): `{"error": "Invalid Amount: 'abc' is not a valid number."}`

---

## 5. Withdraw (`POST /api/withdraw`)

### Savings minimum balance enforcement (expect `400` if balance would fall below `500.00`)
```bash
curl -i -X POST http://localhost:8080/api/withdraw \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"amount":1300}'
```
Expected (`400 Bad Request`):
`{"error": "Insufficient funds: Savings account must maintain a minimum balance of 500.00"}`

### Valid withdrawal
```bash
curl -i -X POST http://localhost:8080/api/withdraw \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"amount":1000}'
```
Expected (`200 OK`): `{"balance": 750.00}`

### Current account overdraft (`1002` starts at `2000.00`, limit `-5000.00`)
After logging into `1002` (PIN `4321`):
- Withdraw `7000` -> `200 OK`: `{"balance": -5000.00}`
- Withdraw `1` -> `400 Bad Request`: `{"error": "Insufficient funds: Current account overdraft limit of 5000.00 exceeded."}`

---

## 6. Transfer (`POST /api/transfer`)

### Atomic failure check (exceeds Savings minimum balance)
```bash
curl -i -X POST http://localhost:8080/api/transfer \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"toAccount":1004,"amount":500}'
```
Expected (`400 Bad Request`) and account `1004` balance remains `0.00`.

### Valid transfer
```bash
curl -i -X POST http://localhost:8080/api/transfer \
  -H "Authorization: <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"toAccount":1004,"amount":100}'
```
Expected (`200 OK`): `{"balance": 650.00}`

---

## 7. Mini Statement (`GET /api/statement`)

```bash
curl -i http://localhost:8080/api/statement -H "Authorization: <TOKEN>"
```
Expected (`200 OK`): returns up to 5 most recent transactions ordered newest first:
```json
{"transactions": [{"type": "TRANSFER_OUT", "amount": 100.00, "balance": 650.00, "time": "...", "description": "Transfer to #1004"}, ...]}
```

---

## 8. Interest Calculation (`GET /api/interest?months=5`)

```bash
curl -i "http://localhost:8080/api/interest?months=5" -H "Authorization: <TOKEN>"
```
Expected (`200 OK`):
- On `SAVINGS` account: `{"interest": ..., "months": 5}` (4% p.a. simple interest)
- On `CURRENT` account: `{"interest": 0.00, "months": 5}`

---

## 9. Concurrency Demo (`POST /api/demo/concurrent`)

```bash
curl -i -X POST http://localhost:8080/api/demo/concurrent \
  -H "Content-Type: application/json" \
  -d '{"threads":100,"amount":100}'
```
Expected (`200 OK`): `expected` is `0.00`, `unsafeResult` is typically non-zero (e.g., `9800.00`), and `safeResult` is `0.00`.

---

## 10. Admin Summary (`GET /api/admin/summary`)

```bash
curl -i http://localhost:8080/api/admin/summary
```
Expected (`200 OK`): JSON containing `accounts`, `accountTypes`, `transactionTypes`, and the 2D `totals` matrix.
