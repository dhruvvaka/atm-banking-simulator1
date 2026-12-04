const TOKEN_KEY = "atm_session_token";
const ACCOUNT_KEY = "atm_account_number";

function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
}

function saveSession(token, accountNumber) {
    sessionStorage.setItem(TOKEN_KEY, token);
    sessionStorage.setItem(ACCOUNT_KEY, String(accountNumber));
}

function clearSession() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(ACCOUNT_KEY);
}

function showMessage(elementId, text, type) {
    const box = document.getElementById(elementId);
    if (!box) {
        return;
    }
    box.textContent = text;
    box.className = "message-box visible " + type;
}

function clearMessage(elementId) {
    const box = document.getElementById(elementId);
    if (!box) {
        return;
    }
    box.textContent = "";
    box.className = "message-box";
}

async function apiRequest(url, options) {
    const opts = options || {};
    const headers = Object.assign({}, opts.headers || {});
    const token = getToken();
    if (token && !headers["Authorization"]) {
        headers["Authorization"] = token;
    }
    if (opts.body && !headers["Content-Type"]) {
        headers["Content-Type"] = "application/json";
    }

    const response = await fetch(url, {
        method: opts.method || "GET",
        headers: headers,
        body: opts.body
    });

    const data = await response.json();
    if (!response.ok) {
        throw new Error(data.error || "Request failed with status " + response.status);
    }
    return data;
}

function formatMoney(value) {
    const num = Number(value);
    if (Number.isNaN(num)) {
        return "0.00";
    }
    return num.toFixed(2);
}

/* ==================== INDEX PAGE (LOGIN + CREATE ACCOUNT) ==================== */

function initIndexPage() {
    const loginForm = document.getElementById("login-form");
    const createForm = document.getElementById("create-form");

    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("status-msg");
        const accountNumber = document.getElementById("login-account").value.trim();
        const pin = document.getElementById("login-pin").value.trim();

        try {
            const result = await apiRequest("/api/login", {
                method: "POST",
                body: JSON.stringify({ accountNumber: accountNumber, pin: pin })
            });
            saveSession(result.token, result.accountNumber);
            window.location.href = "/dashboard.html";
        } catch (err) {
            showMessage("status-msg", err.message, "error");
        }
    });

    createForm.addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("status-msg");
        const name = document.getElementById("create-name").value.trim();
        const type = document.getElementById("create-type").value;
        const initialDeposit = document.getElementById("create-deposit").value.trim();
        const pin = document.getElementById("create-pin").value.trim();

        try {
            const result = await apiRequest("/api/accounts", {
                method: "POST",
                body: JSON.stringify({
                    name: name,
                    type: type,
                    initialDeposit: initialDeposit,
                    pin: pin
                })
            });
            showMessage(
                "status-msg",
                result.message + " Your new account number is " + result.accountNumber + ". You can log in now.",
                "success"
            );
            document.getElementById("login-account").value = result.accountNumber;
            createForm.reset();
        } catch (err) {
            showMessage("status-msg", err.message, "error");
        }
    });
}

/* ==================== DASHBOARD PAGE ==================== */

async function initDashboardPage() {
    if (!getToken()) {
        window.location.href = "/index.html";
        return;
    }

    document.getElementById("logout-btn").addEventListener("click", function () {
        clearSession();
        window.location.href = "/index.html";
    });

    await refreshDashboard();

    document.getElementById("deposit-form").addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("dash-msg");
        const amount = document.getElementById("deposit-amount").value.trim();
        try {
            const data = await apiRequest("/api/deposit", {
                method: "POST",
                body: JSON.stringify({ amount: amount })
            });
            document.getElementById("deposit-form").reset();
            showMessage("dash-msg", "Deposited successfully. Updated balance: " + formatMoney(data.balance), "success");
            await refreshDashboard();
        } catch (err) {
            showMessage("dash-msg", err.message, "error");
        }
    });

    document.getElementById("withdraw-form").addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("dash-msg");
        const amount = document.getElementById("withdraw-amount").value.trim();
        try {
            const data = await apiRequest("/api/withdraw", {
                method: "POST",
                body: JSON.stringify({ amount: amount })
            });
            document.getElementById("withdraw-form").reset();
            showMessage("dash-msg", "Withdrawn successfully. Updated balance: " + formatMoney(data.balance), "success");
            await refreshDashboard();
        } catch (err) {
            showMessage("dash-msg", err.message, "error");
        }
    });

    document.getElementById("transfer-form").addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("dash-msg");
        const toAccount = document.getElementById("transfer-to").value.trim();
        const amount = document.getElementById("transfer-amount").value.trim();
        try {
            const data = await apiRequest("/api/transfer", {
                method: "POST",
                body: JSON.stringify({ toAccount: toAccount, amount: amount })
            });
            document.getElementById("transfer-form").reset();
            showMessage("dash-msg", "Transfer completed. Updated balance: " + formatMoney(data.balance), "success");
            await refreshDashboard();
        } catch (err) {
            showMessage("dash-msg", err.message, "error");
        }
    });

    document.getElementById("interest-form").addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("dash-msg");
        const months = document.getElementById("interest-months").value.trim();
        try {
            const data = await apiRequest("/api/interest?months=" + encodeURIComponent(months));
            document.getElementById("interest-output").textContent =
                "Estimated interest for " + data.months + " month(s) at 4% p.a.: " + formatMoney(data.interest);
        } catch (err) {
            showMessage("dash-msg", err.message, "error");
        }
    });
}

async function refreshDashboard() {
    try {
        const info = await apiRequest("/api/balance");
        document.getElementById("acc-holder").textContent = info.name;
        document.getElementById("acc-number").textContent = info.accountNumber;
        document.getElementById("acc-type").textContent = info.type;
        document.getElementById("acc-balance").textContent = formatMoney(info.balance);

        const interestCard = document.getElementById("interest-card");
        if (info.type === "SAVINGS") {
            interestCard.classList.remove("hidden");
        } else {
            interestCard.classList.add("hidden");
        }

        const statement = await apiRequest("/api/statement");
        const tbody = document.getElementById("statement-body");
        tbody.innerHTML = "";
        const txs = statement.transactions || [];
        if (txs.length === 0) {
            const row = document.createElement("tr");
            row.innerHTML = '<td colspan="5">No transactions recorded yet.</td>';
            tbody.appendChild(row);
        } else {
            for (let i = 0; i < txs.length; i++) {
                const tx = txs[i];
                const row = document.createElement("tr");
                row.innerHTML =
                    "<td>" + escapeHtml(tx.time) + "</td>" +
                    "<td>" + escapeHtml(tx.type) + "</td>" +
                    "<td>" + escapeHtml(tx.description) + "</td>" +
                    '<td class="num">' + formatMoney(tx.amount) + "</td>" +
                    '<td class="num">' + formatMoney(tx.balance) + "</td>";
                tbody.appendChild(row);
            }
        }
    } catch (err) {
        showMessage("dash-msg", err.message, "error");
    }
}

/* ==================== CONCURRENCY DEMO PAGE ==================== */

function initDemoPage() {
    const form = document.getElementById("demo-form");
    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("demo-msg");
        const threads = document.getElementById("demo-threads").value.trim();
        const amount = document.getElementById("demo-amount").value.trim();

        try {
            const data = await apiRequest("/api/demo/concurrent", {
                method: "POST",
                body: JSON.stringify({ threads: threads, amount: amount })
            });
            document.getElementById("demo-results").classList.remove("hidden");
            document.getElementById("res-initial").textContent = formatMoney(data.initialBalance);
            document.getElementById("res-expected").textContent = formatMoney(data.expected);
            document.getElementById("res-unsafe").textContent = formatMoney(data.unsafeResult);
            document.getElementById("res-unsafe-time").textContent = data.unsafeTimeMs + " ms";
            document.getElementById("res-safe").textContent = formatMoney(data.safeResult);
            document.getElementById("res-safe-time").textContent = data.safeTimeMs + " ms";
            showMessage("demo-msg", "Completed " + data.threads + " concurrent withdrawals of " + formatMoney(data.amount) + ".", "success");
        } catch (err) {
            showMessage("demo-msg", err.message, "error");
        }
    });
}

/* ==================== ADMIN SUMMARY PAGE ==================== */

async function initAdminPage() {
    document.getElementById("refresh-admin-btn").addEventListener("click", loadAdminSummary);
    await loadAdminSummary();
}

async function loadAdminSummary() {
    clearMessage("admin-msg");
    try {
        const data = await apiRequest("/api/admin/summary");

        const accBody = document.getElementById("admin-accounts-body");
        accBody.innerHTML = "";
        const accounts = data.accounts || [];
        for (let i = 0; i < accounts.length; i++) {
            const acc = accounts[i];
            const typeClass = acc.type === "SAVINGS" ? "badge-savings" : "badge-current";
            const statusBadge = acc.locked
                ? '<span class="badge badge-locked">LOCKED</span>'
                : '<span class="badge badge-active">ACTIVE</span>';
            const row = document.createElement("tr");
            row.innerHTML =
                "<td>" + acc.accountNumber + "</td>" +
                "<td>" + escapeHtml(acc.name) + "</td>" +
                '<td><span class="badge ' + typeClass + '">' + escapeHtml(acc.type) + "</span></td>" +
                '<td class="num">' + formatMoney(acc.balance) + "</td>" +
                "<td>" + statusBadge + "</td>";
            accBody.appendChild(row);
        }

        const headerRow = document.getElementById("totals-header-row");
        headerRow.innerHTML = "<th>Account Type</th>";
        const txTypes = data.transactionTypes || [];
        for (let j = 0; j < txTypes.length; j++) {
            const th = document.createElement("th");
            th.className = "num";
            th.textContent = txTypes[j];
            headerRow.appendChild(th);
        }

        const totalsBody = document.getElementById("admin-totals-body");
        totalsBody.innerHTML = "";
        const accTypes = data.accountTypes || [];
        const totals = data.totals || [];
        for (let i = 0; i < accTypes.length; i++) {
            const row = document.createElement("tr");
            let html = "<td><strong>" + escapeHtml(accTypes[i]) + "</strong></td>";
            for (let j = 0; j < txTypes.length; j++) {
                html += '<td class="num">' + formatMoney(totals[i][j]) + "</td>";
            }
            row.innerHTML = html;
            totalsBody.appendChild(row);
        }
    } catch (err) {
        showMessage("admin-msg", err.message, "error");
    }
}

function escapeHtml(text) {
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}
