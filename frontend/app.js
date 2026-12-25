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
    const textEl = box.querySelector(".alert-text");
    if (textEl) {
        textEl.textContent = text;
    } else {
        box.textContent = text;
    }
    box.className = "alert-banner visible " + type;
}

function clearMessage(elementId) {
    const box = document.getElementById(elementId);
    if (!box) {
        return;
    }
    const textEl = box.querySelector(".alert-text");
    if (textEl) {
        textEl.textContent = "";
    }
    box.className = "alert-banner";
}

function bindAlertCloseButtons() {
    const closeButtons = document.querySelectorAll(".alert-close");
    for (let i = 0; i < closeButtons.length; i++) {
        closeButtons[i].addEventListener("click", function () {
            const banner = closeButtons[i].closest(".alert-banner");
            if (banner) {
                clearMessage(banner.id);
            }
        });
    }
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

function formatCurrency(value) {
    const num = Number(value);
    if (Number.isNaN(num)) {
        return "₹0.00";
    }
    const sign = num < 0 ? "-" : "";
    const absFormatted = Math.abs(num).toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
    return sign + "₹" + absFormatted;
}

function escapeHtml(text) {
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}

/* ==================== INDEX PAGE (LOGIN + CREATE ACCOUNT) ==================== */

function initIndexPage() {
    bindAlertCloseButtons();

    const tabLogin = document.getElementById("tab-login");
    const tabCreate = document.getElementById("tab-create");
    const panelLogin = document.getElementById("panel-login");
    const panelCreate = document.getElementById("panel-create");

    function switchAuthTab(mode) {
        if (mode === "create") {
            tabCreate.classList.add("active");
            tabLogin.classList.remove("active");
            panelCreate.classList.remove("hidden");
            panelLogin.classList.add("hidden");
        } else {
            tabLogin.classList.add("active");
            tabCreate.classList.remove("active");
            panelLogin.classList.remove("hidden");
            panelCreate.classList.add("hidden");
        }
    }

    tabLogin.addEventListener("click", function () {
        switchAuthTab("login");
    });

    tabCreate.addEventListener("click", function () {
        switchAuthTab("create");
    });

    const fillSavingsBtn = document.getElementById("fill-savings-btn");
    const fillCurrentBtn = document.getElementById("fill-current-btn");
    if (fillSavingsBtn) {
        fillSavingsBtn.addEventListener("click", function () {
            switchAuthTab("login");
            document.getElementById("login-account").value = "1001";
            document.getElementById("login-pin").value = "1234";
            showMessage("status-msg", "Populated Savings Account #1001 (PIN: 1234). Click Login to continue.", "success");
        });
    }
    if (fillCurrentBtn) {
        fillCurrentBtn.addEventListener("click", function () {
            switchAuthTab("login");
            document.getElementById("login-account").value = "1002";
            document.getElementById("login-pin").value = "4321";
            showMessage("status-msg", "Populated Current Account #1002 (PIN: 4321). Click Login to continue.", "success");
        });
    }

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
                result.message + " Account #" + result.accountNumber + " created. Sign in with your PIN.",
                "success"
            );
            createForm.reset();
            switchAuthTab("login");
            document.getElementById("login-account").value = result.accountNumber;
            document.getElementById("login-pin").focus();
        } catch (err) {
            showMessage("status-msg", err.message, "error");
        }
    });
}

/* ==================== DASHBOARD PAGE ==================== */

async function initDashboardPage() {
    bindAlertCloseButtons();

    if (!getToken()) {
        window.location.href = "/index.html";
        return;
    }

    document.getElementById("logout-btn").addEventListener("click", function () {
        clearSession();
        window.location.href = "/index.html";
    });

    const txTabs = document.querySelectorAll(".u-tab[data-tx-tab]");
    const txPanels = {
        deposit: document.getElementById("panel-deposit"),
        withdraw: document.getElementById("panel-withdraw"),
        transfer: document.getElementById("panel-transfer")
    };

    function activateTxTab(tabName) {
        for (let i = 0; i < txTabs.length; i++) {
            const isActive = txTabs[i].getAttribute("data-tx-tab") === tabName;
            txTabs[i].classList.toggle("active", isActive);
        }
        const keys = Object.keys(txPanels);
        for (let j = 0; j < keys.length; j++) {
            const key = keys[j];
            txPanels[key].classList.toggle("hidden", key !== tabName);
        }
    }

    for (let i = 0; i < txTabs.length; i++) {
        txTabs[i].addEventListener("click", function () {
            activateTxTab(txTabs[i].getAttribute("data-tx-tab"));
        });
    }

    const amountChips = document.querySelectorAll(".chip-btn[data-amount-target]");
    for (let i = 0; i < amountChips.length; i++) {
        amountChips[i].addEventListener("click", function () {
            const targetId = amountChips[i].getAttribute("data-amount-target");
            const preset = amountChips[i].getAttribute("data-amount-value");
            const input = document.getElementById(targetId);
            if (input) {
                input.value = preset;
                input.focus();
            }
        });
    }

    const refPills = document.querySelectorAll(".chip-btn[data-transfer-ref]");
    for (let i = 0; i < refPills.length; i++) {
        refPills[i].addEventListener("click", function () {
            const targetAcc = refPills[i].getAttribute("data-transfer-ref");
            activateTxTab("transfer");
            const toInput = document.getElementById("transfer-to");
            if (toInput) {
                toInput.value = targetAcc;
                document.getElementById("transfer-amount").focus();
            }
        });
    }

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
            showMessage("dash-msg", "Deposit confirmed. Updated balance: " + formatCurrency(data.balance), "success");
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
            showMessage("dash-msg", "Withdrawal confirmed. Updated balance: " + formatCurrency(data.balance), "success");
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
            showMessage("dash-msg", "Atomic transfer completed. Updated balance: " + formatCurrency(data.balance), "success");
            await refreshDashboard();
        } catch (err) {
            showMessage("dash-msg", err.message, "error");
        }
    });

    document.getElementById("interest-form").addEventListener("submit", async function (event) {
        event.preventDefault();
        clearMessage("dash-msg");
        const months = document.getElementById("interest-months").value.trim();
        const readout = document.getElementById("interest-output");
        try {
            const data = await apiRequest("/api/interest?months=" + encodeURIComponent(months));
            readout.textContent =
                "Simple Interest (" + data.months + " mo @ 4% p.a.): " + formatCurrency(data.interest);
            readout.classList.add("visible");
        } catch (err) {
            readout.classList.remove("visible");
            showMessage("dash-msg", err.message, "error");
        }
    });
}

async function refreshDashboard() {
    try {
        const info = await apiRequest("/api/balance");
        document.getElementById("acc-holder").textContent = info.name;
        document.getElementById("acc-number").textContent = "#" + info.accountNumber;
        document.getElementById("acc-type").textContent = info.type;
        document.getElementById("acc-balance").textContent = formatCurrency(info.balance);

        const rulePill = document.getElementById("acc-rule-pill");
        const interestCard = document.getElementById("interest-card");
        if (info.type === "SAVINGS") {
            rulePill.textContent = "SAVINGS \u2022 4% P.A. \u2022 MIN \u20B9500";
            interestCard.classList.remove("hidden");
        } else {
            rulePill.textContent = "CURRENT \u2022 OVERDRAFT \u20B95,000";
            interestCard.classList.add("hidden");
        }

        const statement = await apiRequest("/api/statement");
        const tbody = document.getElementById("statement-body");
        tbody.innerHTML = "";
        const txs = statement.transactions || [];
        if (txs.length === 0) {
            const row = document.createElement("tr");
            row.innerHTML = '<td colspan="5" style="color: var(--text-muted);">No transactions recorded yet.</td>';
            tbody.appendChild(row);
        } else {
            for (let i = 0; i < txs.length; i++) {
                const tx = txs[i];
                const isCredit = tx.type === "DEPOSIT" || tx.type === "TRANSFER_IN";
                const typeBadgeClass = isCredit ? "badge-emerald" : "badge-rose";
                const amountPrefix = isCredit ? "+" : "-";
                const row = document.createElement("tr");
                row.innerHTML =
                    '<td><span class="badge ' + typeBadgeClass + '">' + escapeHtml(tx.type) + "</span></td>" +
                    '<td class="num">' + amountPrefix + formatCurrency(tx.amount) + "</td>" +
                    '<td class="num">' + formatCurrency(tx.balance) + "</td>" +
                    '<td class="time-cell">' + escapeHtml(tx.time) + "</td>" +
                    '<td><span class="badge badge-slate">' + escapeHtml(tx.description) + "</span></td>";
                tbody.appendChild(row);
            }
        }
    } catch (err) {
        showMessage("dash-msg", err.message, "error");
    }
}

/* ==================== CONCURRENCY DEMO PAGE ==================== */

function initDemoPage() {
    bindAlertCloseButtons();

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
            document.getElementById("res-initial-unsafe").textContent = formatCurrency(data.initialBalance);
            document.getElementById("res-expected-unsafe").textContent = formatCurrency(data.expected);
            document.getElementById("res-unsafe").textContent = formatCurrency(data.unsafeResult);
            document.getElementById("res-unsafe-time").textContent = data.unsafeTimeMs + " ms";

            document.getElementById("res-initial-safe").textContent = formatCurrency(data.initialBalance);
            document.getElementById("res-expected-safe").textContent = formatCurrency(data.expected);
            document.getElementById("res-safe").textContent = formatCurrency(data.safeResult);
            document.getElementById("res-safe-time").textContent = data.safeTimeMs + " ms";

            showMessage(
                "demo-msg",
                "Stress test complete: " + data.threads + " concurrent withdrawals of " + formatCurrency(data.amount) + ".",
                "success"
            );
        } catch (err) {
            showMessage("demo-msg", err.message, "error");
        }
    });
}

/* ==================== ADMIN MATRIX PAGE ==================== */

async function initAdminPage() {
    bindAlertCloseButtons();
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
            const typeClass = acc.type === "SAVINGS" ? "badge-orange" : "badge-slate";
            const statusBadge = acc.locked
                ? '<span class="badge badge-rose">LOCKED</span>'
                : '<span class="badge badge-emerald">ACTIVE</span>';
            const row = document.createElement("tr");
            row.innerHTML =
                '<td class="mono">#' + acc.accountNumber + "</td>" +
                "<td>" + escapeHtml(acc.name) + "</td>" +
                '<td><span class="badge ' + typeClass + '">' + escapeHtml(acc.type) + "</span></td>" +
                '<td class="num">' + formatCurrency(acc.balance) + "</td>" +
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
        const thRowTotal = document.createElement("th");
        thRowTotal.className = "num";
        thRowTotal.textContent = "ROW TOTAL";
        headerRow.appendChild(thRowTotal);

        const totalsBody = document.getElementById("admin-totals-body");
        totalsBody.innerHTML = "";
        const accTypes = data.accountTypes || [];
        const totals = data.totals || [];
        const colTotals = [];
        for (let j = 0; j < txTypes.length; j++) {
            colTotals.push(0);
        }
        let grandTotal = 0;

        for (let i = 0; i < accTypes.length; i++) {
            const row = document.createElement("tr");
            let rowSum = 0;
            let html = '<td><span class="badge badge-orange">' + escapeHtml(accTypes[i]) + "</span></td>";
            for (let j = 0; j < txTypes.length; j++) {
                const val = Number(totals[i][j]) || 0;
                rowSum += val;
                colTotals[j] += val;
                html += '<td class="num">' + formatCurrency(val) + "</td>";
            }
            grandTotal += rowSum;
            html += '<td class="num" style="font-weight: 700; color: var(--accent);">' + formatCurrency(rowSum) + "</td>";
            row.innerHTML = html;
            totalsBody.appendChild(row);
        }

        const totalRow = document.createElement("tr");
        totalRow.className = "total-row";
        let totalHtml = "<td>COLUMN TOTAL</td>";
        for (let j = 0; j < txTypes.length; j++) {
            totalHtml += '<td class="num">' + formatCurrency(colTotals[j]) + "</td>";
        }
        totalHtml += '<td class="num" style="color: var(--accent);">' + formatCurrency(grandTotal) + "</td>";
        totalRow.innerHTML = totalHtml;
        totalsBody.appendChild(totalRow);
    } catch (err) {
        showMessage("admin-msg", err.message, "error");
    }
}
