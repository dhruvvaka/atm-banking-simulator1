# Frontend UI & Brand Specification — VaultJ

## 1. Constraints (Strict Adherence to PRD)
- **Tech Stack:** Plain HTML, CSS, and vanilla JavaScript (`fetch()`) only. No React, Tailwind, Bootstrap, external icon libraries, or build tools.
- **Files:** Keep the exact structure inside `frontend/`: `index.html`, `dashboard.html`, `demo.html`, `admin.html`, `style.css`, and `app.js`.
- **Scope:** Do not add any new backend endpoints or out-of-scope features. Map all UI actions strictly to the existing `/api/*` endpoints in `PRD_ATM_Banking_Simulator.md`.
- **Compatibility:** Preserve all existing Java backend code, API routes, request/response JSON keys, `sessionStorage` token handling, and `BankException` error handling.

---

## 2. Brand Identity: VaultJ
- **Brand Name:** `VaultJ`
- **Navbar Wordmark:** Bold crisp white `VAULTJ` (`Inter`, uppercase, tracked) paired with a dark-orange pill badge reading `JDK 11+ // VTU LAB`.
- **Custom Inline SVG Logo (`36x36`):** Detailed bespoke inline `<svg>` in the top-left navbar across all pages inside a dark obsidian rounded badge (`#14171F`) with subtle orange border glow:
  - Geometric bank vault combination dial / mechanical locking gear ring (concentric notched circle, dial ticks, and locking bolts).
  - Interlocking **`V` and `J`** monogram drawn in glowing molten orange strokes (`#F97316` / `#FF5A1F`).

---

## 3. Visual Design System (`style.css`) — Matte Obsidian Black & Electric Orange
- **Color Palette:**
  - **Primary Canvas Background:** `#0B0D10`
  - **Card & Panel Surfaces:** `#12151B` and `#161A22` with `1px solid rgba(249, 115, 22, 0.24)`, `12px` border radius, and ambient glow `0 0 24px rgba(249, 115, 22, 0.08)`
  - **Elevated Input / Table Header Surface:** `#1A1F29` with `1px solid #2A303C` border (focus ring: `border-color: #F97316; box-shadow: 0 0 0 3px rgba(249, 115, 22, 0.18)`)
  - **Primary Accent & CTA Buttons:** Glowing Electric Orange `#F97316` (hover `#EA580C`, glow `0 0 16px rgba(249, 115, 22, 0.35)`) with `#FFFFFF` bold text
  - **Text Hierarchy:** `#F8FAFC` primary headings/amounts, `#94A3B8` secondary labels, `#F97316` active tabs, badges, and highlights
  - **Semantic Badges:** Emerald (`#10B981`) for safe thread runs / credits; Rose/Amber (`#F43F5E` / `#F59E0B`) for errors / debits / unsafe race condition runs
- **Typography:**
  - Load `Inter` and `JetBrains Mono` from Google Fonts via `<link>` in `<head>`.
  - Apply `font-family: 'JetBrains Mono', monospace; font-variant-numeric: tabular-nums;` to all balances, account numbers, timestamps, matrix numbers, and thread execution timings.
- **Unified Dismissible Inline Alert Banner:**
  - Render a dismissible inline alert banner at the top of `<main>` on every page to display `{"error": "..."}` messages from `BankException` responses (`400`, `401`, `403`, `404`) and confirmation feedback (never use `alert()`).

---

## 4. Shared Navigation Bar & Viva Footer Strip (All Pages)
- **Top Navbar:**
  - **Left:** Custom `36x36` VaultJ vault-dial `VJ` SVG logo + `VAULTJ` wordmark + `JDK 11+ // VTU LAB` badge.
  - **Center:** Navigation links (`Home`, `Dashboard`, `Concurrency Demo`, `Admin Matrix`) with an elevated pill highlight on the active page.
  - **Right:** Status pill (`Status: Operational (Localhost:8080)`) and glowing orange primary button (`Launch Simulator` on `index.html`, `demo.html`, `admin.html`; `Logout` on `dashboard.html`).
- **Viva Reference Strip:**
  - Compact footer strip mapping `EXP 1: 2D Matrix` through `EXP 10: Wrapper Classes` to their Java classes (`Bank.java`, `TransactionStack.java`, `Account.java`, `SavingsAccount.java`, `Transactable.java`, `atm.*`, `BankException.java`, `ConcurrencyDemo.java`, `AccountType.java`, `InputParser.java`).

---

## 5. Page-by-Page Structure

### A. `index.html` (Home, Login & Create Account)
- **Hero Split Section:**
  - **Left Column:** Headline (*"Thread-Safe ATM & Core Banking Simulator"*), subtext highlighting pure JDK `HttpServer`, custom exception handling, and multithreading, plus a secondary outline CTA button linking directly to `demo.html`.
  - **Right Column:** Tabbed authentication card switching cleanly between **Login** (`POST /api/login`) and **Create Account** (`POST /api/accounts`). Below the Login submit button, include 1-click quick-fill pills (`Fill Savings #1001` and `Fill Current #1002`) to populate the startup-seeded credentials.
- **Account Tier Rules Comparison:** Two side-by-side cards comparing **Savings Account** (`₹1,000` min opening deposit, `₹500` min balance guardrail, `4% p.a.` simple interest) vs. **Current Account** (`₹0` min opening deposit, `₹5,000` overdraft limit down to `-₹5,000`, `0%` interest).
- **Core Capabilities Grid (6 Cards):** Polymorphic Accounts (`Account` subclasses), Deadlock-Free Atomic Transfers, Bounded `TransactionStack` (Capacity 5), 3-Strike PIN Lockout, Custom `BankException` Guardrails, and Admin 2D Matrix Summary.
- **Concurrency Callout Banner & Viva Footer Strip:** Full-width banner linking to `demo.html` to stress-test 100 concurrent threads, followed by the `EXP 1`–`EXP 10` viva footer strip.

### B. `dashboard.html` (Customer Workspace)
- **Top Balance Hero Card:** Full-width dark card with subtle orange border glow displaying `AVAILABLE BALANCE` in large crisp white monospace numerals (`₹5,300.00`), solid glowing orange pill badge showing dynamic polymorphic rules (`SAVINGS • 4% P.A. • MIN ₹500` or `CURRENT • OVERDRAFT ₹5,000`), alongside `ACCOUNT HOLDER`, `ACCOUNT NUMBER`, `ACCOUNT TYPE`, and quick reference pills (`Savings #1001`, `Current #1002`).
- **2-Column Asymmetric Workspace (`1.1fr 0.9fr`):**
  - **Left Column:**
    1. **Execute Transaction Card:** Tabbed switcher (`[ Deposit ]`, `[ Withdraw ]`, `[ Transfer ]`) with electric orange active bottom indicator, quick-amount chips (`+₹500`, `+₹1,000`, `+₹5,000`) populating the active amount input, and glowing orange submit button (`Confirm Deposit`, `Confirm Withdraw`, `Confirm Transfer`).
    2. **Savings Interest Calculator (4% p.a.):** Months input, `Calculate Interest` button (`GET /api/interest`), and bold orange monospace calculated interest readout (automatically hidden for `CURRENT` accounts).
  - **Right Column:**
    - **Mini Statement (Last 5 Transactions):** Live ledger table (`GET /api/statement`) showing newest-first entries with columns `TYPE`, `AMOUNT`, `BALANCE`, `TIME`, and `DETAILS` badge.
- **Bottom Concurrency Banner & Viva Strip:** Summary of `LAB EXP 8: Multithreading` (`Run 1: Unsafe` vs `Run 2: Safe`) with a glowing orange `Run Concurrency Stress Test` button linking to `demo.html`, plus the `EXP 1`–`EXP 10` viva bar.

### C. `demo.html` (Concurrency Race-Condition Demo)
- Top control card for `threads` (default `100`, max `200`) and `amount` (default `100`) with a glowing orange `Run Concurrency Stress Test` button (`POST /api/demo/concurrent`).
- Side-by-side comparison cards: **Run 1 (`withdrawUnsafe`)** showing the non-zero race-condition balance in warning amber/rose, and **Run 2 (`synchronized withdraw`)** showing exact `₹0.00` final balance and execution time (`ms`) in glowing orange/emerald, plus a concise plain-English explanation of the race condition.

### D. `admin.html` (Admin Matrix Summary)
- Styled accounts directory table and the 2D `totals[][]` matrix grid (`GET /api/admin/summary`) with right-aligned monospace values and bold row/column totals.
