// ============================================================
// Vendor Management System - frontend controller
// Talks to the Java backend (WebServer.java) via fetch(); the
// backend forwards everything to the same OOP model/service
// classes used by the console app.
// ============================================================

const API = "/api";

// ---------- Tab navigation ----------
document.querySelectorAll(".nav-item").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach(b => b.classList.remove("active"));
    document.querySelectorAll(".tab").forEach(t => t.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById("tab-" + btn.dataset.tab).classList.add("active");
  });
});

// ---------- Helpers ----------
async function apiGet(path) {
  const res = await fetch(API + path);
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

async function apiPost(path, fields) {
  const body = new URLSearchParams(fields);
  const res = await fetch(API + path, { method: "POST", body });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Request failed");
  return data;
}

function rupee(n) {
  return "₹" + Number(n).toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function showMsg(id, text, ok) {
  const el = document.getElementById(id);
  el.textContent = text;
  el.className = "form-msg " + (ok ? "ok" : "err");
}

function emptyRow(colspan, label) {
  return `<tr class="empty-row"><td colspan="${colspan}">${label}</td></tr>`;
}

// ---------- Global refresh ----------
async function refreshAll() {
  try {
    await Promise.all([loadDashboard(), loadVendors(), loadProducts(), loadOrders(), loadInvoices()]);
    document.getElementById("server-status").textContent = "live";
  } catch (e) {
    document.getElementById("server-status").textContent = "offline";
  }
}

// ---------- Dashboard ----------
async function loadDashboard() {
  const r = await apiGet("/report");
  document.getElementById("stat-vendors").textContent = r.vendorCount;
  document.getElementById("stat-orders").textContent = r.orderCount;
  document.getElementById("stat-invoices").textContent = r.invoiceCount;
  document.getElementById("stat-invoiced").textContent = rupee(r.totalInvoiced);
  document.getElementById("stat-collected").textContent = rupee(r.totalCollected);
  document.getElementById("stat-pending").textContent = rupee(r.totalPending);

  const maxRating = 5;
  const list = document.getElementById("top-vendors");
  if (r.topVendors.length === 0) {
    list.innerHTML = `<p class="mono">No vendors yet.</p>`;
  } else {
    list.innerHTML = r.topVendors.map((v, i) => `
      <div class="rank-row">
        <span class="rank-idx">${String(i + 1).padStart(2, "0")}</span>
        <span class="rank-name">${v.name}</span>
        <span class="rank-bar-track"><span class="rank-bar-fill" style="width:${(v.rating / maxRating) * 100}%"></span></span>
        <span class="rank-score">${v.rating}/5</span>
      </div>
    `).join("");
  }
}

// ---------- Vendors ----------
let vendorCache = [];

async function loadVendors() {
  const vendors = await apiGet("/vendors");
  vendorCache = vendors;

  document.getElementById("count-vendors").textContent = vendors.length;
  const tbody = document.getElementById("table-vendors");
  tbody.innerHTML = vendors.length ? vendors.map(v => `
    <tr>
      <td class="mono">#${v.id}</td>
      <td>${v.businessName}</td>
      <td>${v.name}<br><span class="mono">${v.email}</span></td>
      <td>${v.category}</td>
      <td>${v.productCount}</td>
      <td class="mono">${v.avgRating}/5</td>
    </tr>
  `).join("") : emptyRow(6, "No vendors registered yet.");

  // populate all vendor <select> dropdowns across tabs
  const opts = `<option value="">Select vendor…</option>` +
    vendors.map(v => `<option value="${v.id}">${v.businessName} (#${v.id})</option>`).join("");
  ["select-vendor-product", "select-vendor-order", "select-vendor-rating"].forEach(id => {
    const el = document.getElementById(id);
    const prev = el.value;
    el.innerHTML = opts;
    if ([...el.options].some(o => o.value === prev)) el.value = prev;
  });
  renderRatingCards(vendors);
}

document.getElementById("form-vendor").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/vendors", f);
    showMsg("msg-vendor", "Vendor registered successfully.", true);
    e.target.reset();
    await loadVendors();
  } catch (err) {
    showMsg("msg-vendor", err.message, false);
  }
});

// ---------- Products ----------
async function loadProducts() {
  const products = await apiGet("/products");
  document.getElementById("count-products").textContent = products.length;
  const tbody = document.getElementById("table-products");
  tbody.innerHTML = products.length ? products.map(p => `
    <tr>
      <td class="mono">#${p.id}</td>
      <td>${p.name}${p.description ? `<br><span class="mono">${p.description}</span>` : ""}</td>
      <td>${p.vendorName}</td>
      <td class="mono">${rupee(p.price)}</td>
      <td class="mono">${p.stock}</td>
    </tr>
  `).join("") : emptyRow(5, "No products added yet.");
}

document.getElementById("form-product").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/products", f);
    showMsg("msg-product", "Product added successfully.", true);
    e.target.reset();
    await Promise.all([loadProducts(), loadVendors()]);
  } catch (err) {
    showMsg("msg-product", err.message, false);
  }
});

// react to vendor selection -> populate product dropdown for orders
document.getElementById("select-vendor-order").addEventListener("change", async (e) => {
  const vendorId = e.target.value;
  const productSelect = document.getElementById("select-product-order");
  if (!vendorId) {
    productSelect.innerHTML = `<option value="">Select a vendor first</option>`;
    return;
  }
  const products = await apiGet("/products?vendorId=" + vendorId);
  productSelect.innerHTML = products.length
    ? products.map(p => `<option value="${p.id}">${p.name} — ${rupee(p.price)} (stock ${p.stock})</option>`).join("")
    : `<option value="">No products for this vendor</option>`;
});

// ---------- Orders ----------
async function loadOrders() {
  const orders = await apiGet("/orders");
  document.getElementById("count-orders").textContent = orders.length;

  const tbody = document.getElementById("table-orders");
  tbody.innerHTML = orders.length ? orders.map(o => `
    <tr>
      <td class="mono">PO#${o.id}</td>
      <td>${o.vendorName}</td>
      <td>${o.lines.map(l => `${l.productName} × ${l.quantity}`).join("<br>")}</td>
      <td class="mono">${rupee(o.total)}</td>
      <td><span class="badge ${o.status}">${o.status}</span></td>
      <td class="mono">${o.date}</td>
    </tr>
  `).join("") : emptyRow(6, "No purchase orders yet.");

  const optsStatus = orders.map(o => `<option value="${o.id}">PO#${o.id} — ${o.vendorName}</option>`).join("");
  const optsInvoice = orders.map(o => `<option value="${o.id}">PO#${o.id} — ${o.vendorName} (${rupee(o.total)})</option>`).join("");
  setSelectOptions("select-order-status", `<option value="">Select order…</option>` + optsStatus);
  setSelectOptions("select-order-invoice", `<option value="">Select order…</option>` + optsInvoice);
}

function setSelectOptions(id, html) {
  const el = document.getElementById(id);
  const prev = el.value;
  el.innerHTML = html;
  if ([...el.options].some(o => o.value === prev)) el.value = prev;
}

document.getElementById("form-order").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/orders", f);
    showMsg("msg-order", "Purchase order created.", true);
    e.target.reset();
    document.getElementById("select-product-order").innerHTML = `<option value="">Select a vendor first</option>`;
    await Promise.all([loadOrders(), loadDashboard()]);
  } catch (err) {
    showMsg("msg-order", err.message, false);
  }
});

document.getElementById("form-order-status").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/orders/status", f);
    showMsg("msg-order-status", "Order status updated.", true);
    await loadOrders();
  } catch (err) {
    showMsg("msg-order-status", err.message, false);
  }
});

// ---------- Invoices & Payments ----------
async function loadInvoices() {
  const invoices = await apiGet("/invoices");
  document.getElementById("count-invoices").textContent = invoices.length;

  const tbody = document.getElementById("table-invoices");
  tbody.innerHTML = invoices.length ? invoices.map(i => `
    <tr>
      <td class="mono">Inv#${i.id}</td>
      <td class="mono">PO#${i.orderId}</td>
      <td>${i.vendorName}</td>
      <td class="mono">${rupee(i.total)}</td>
      <td class="mono">${rupee(i.pending)}</td>
      <td><span class="badge ${i.status}">${i.status.replace("_", " ")}</span></td>
      <td class="mono">${i.dueDate}</td>
    </tr>
  `).join("") : emptyRow(7, "No invoices generated yet.");

  const optsPay = invoices.filter(i => i.status !== "PAID")
    .map(i => `<option value="${i.id}">Inv#${i.id} — ${i.vendorName} (pending ${rupee(i.pending)})</option>`).join("");
  setSelectOptions("select-invoice-payment", `<option value="">Select invoice…</option>` + optsPay);
}

document.getElementById("form-invoice").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/invoices", f);
    showMsg("msg-invoice", "Invoice generated.", true);
    e.target.reset();
    await Promise.all([loadInvoices(), loadDashboard()]);
  } catch (err) {
    showMsg("msg-invoice", err.message, false);
  }
});

document.getElementById("form-payment").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/payments", f);
    showMsg("msg-payment", "Payment recorded.", true);
    e.target.reset();
    await Promise.all([loadInvoices(), loadDashboard()]);
  } catch (err) {
    showMsg("msg-payment", err.message, false);
  }
});

// ---------- Ratings ----------
function renderRatingCards(vendors) {
  const wrap = document.getElementById("rating-cards");
  wrap.innerHTML = vendors.length ? vendors.map(v => `
    <div class="rating-card">
      <div class="rc-name">${v.businessName}</div>
      <div class="rc-score">${v.avgRating} <small>/ 5 avg</small></div>
    </div>
  `).join("") : `<p class="mono">No vendors yet.</p>`;
}

document.getElementById("form-rating").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try {
    await apiPost("/ratings", f);
    showMsg("msg-rating", "Rating submitted.", true);
    e.target.reset();
    await Promise.all([loadVendors(), loadDashboard()]);
  } catch (err) {
    showMsg("msg-rating", err.message, false);
  }
});

// ---------- Init ----------
refreshAll();
setInterval(refreshAll, 15000); // keep dashboard fresh if used by multiple people
