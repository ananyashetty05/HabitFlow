const BACKEND_ORIGIN = "";
const TOKEN_KEY = "habitflow_token";
const ADMIN_FLAG_KEY = "habitflow_is_admin";

const state = {
  token: localStorage.getItem(TOKEN_KEY),
  isAdmin: localStorage.getItem(ADMIN_FLAG_KEY) === "true",
  users: [],
  query: "",
};

const els = {
  adminStatus: document.getElementById("adminStatus"),
  adminLogoutBtn: document.getElementById("adminLogoutBtn"),
  adminBanner: document.getElementById("adminBanner"),
  adminSearchInput: document.getElementById("adminSearchInput"),
  adminUsersBody: document.getElementById("adminUsersBody"),
  userCount: document.getElementById("userCount"),
  adminSummary: document.getElementById("adminSummary"),
};

function redirectToLogin() {
  window.location.href = "/admin-login.html";
}

function clearAdminSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ADMIN_FLAG_KEY);
}

function logout() {
  clearAdminSession();
  redirectToLogin();
}

function showBanner(message, type = "info") {
  els.adminBanner.textContent = message;
  els.adminBanner.classList.remove("hidden", "error-banner", "success-banner");
  if (type === "error") els.adminBanner.classList.add("error-banner");
  else if (type === "success") els.adminBanner.classList.add("success-banner");
}

async function api(path, options = {}) {
  const response = await fetch(`${BACKEND_ORIGIN}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}),
      ...(options.headers || {}),
    },
    ...options,
  });

  if (response.status === 401 || response.status === 403) {
    clearAdminSession();
    redirectToLogin();
    throw new Error("Admin access required.");
  }

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || `Request failed: ${response.status}`);
  }

  if (response.status === 204 || response.status === 200 && response.headers.get("content-length") === "0") {
    return null;
  }

  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

function filteredUsers() {
  const query = state.query.trim().toLowerCase();
  if (!query) return [...state.users].sort((a, b) => a.id - b.id);
  return state.users
    .filter((u) =>
      (u.name || "").toLowerCase().includes(query) ||
      (u.email || "").toLowerCase().includes(query) ||
      String(u.id).includes(query)
    )
    .sort((a, b) => a.id - b.id);
}

function renderUsers() {
  const users = filteredUsers();
  const pendingCount = state.users.filter(u => !u.adminVerified).length;
  els.userCount.textContent = String(state.users.length);
  els.adminSummary.textContent =
    state.users.length > 0
      ? `${users.length} user${users.length === 1 ? "" : "s"} shown · ${pendingCount} pending approval`
      : "No registered users found.";
  els.adminStatus.textContent = "Admin session verified";

  if (!users.length) {
    els.adminUsersBody.innerHTML = `<tr><td colspan="7">No users match the current search.</td></tr>`;
    return;
  }

  els.adminUsersBody.innerHTML = users.map((user) => {
    const verificationBadge = user.adminVerified
      ? `<span class="badge badge-approved">Approved</span>`
      : `<span class="badge badge-pending">Pending</span>`;

    const statusBadge = user.active
      ? `<span class="badge badge-active">Active</span>`
      : `<span class="badge badge-inactive">Inactive</span>`;

    const actionButtons = !user.adminVerified
      ? `
        <button class="approve-button" type="button" data-user-approve="${user.id}">Approve</button>
        <button class="reject-button" type="button" data-user-reject="${user.id}">Reject</button>
        <button class="delete-button" type="button" data-user-delete="${user.id}">Delete</button>
      `
      : `
        <button class="reject-button" type="button" data-user-reject="${user.id}">Revoke</button>
        <button class="delete-button" type="button" data-user-delete="${user.id}">Delete</button>
      `;

    return `
      <tr class="${!user.adminVerified ? "row-pending" : ""}">
        <td>${user.id}</td>
        <td>${escapeHtml(user.name || "-")}</td>
        <td>${escapeHtml(user.email || "-")}</td>
        <td>${statusBadge}</td>
        <td>${user.emailVerified ? "✓" : "✗"}</td>
        <td>${verificationBadge}</td>
        <td class="action-cell">${actionButtons}</td>
      </tr>
    `;
  }).join("");
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

async function loadUsers() {
  state.users = await api("/api/admin/users");
  renderUsers();
}

async function approveUser(id) {
  const user = state.users.find(u => u.id === id);
  if (!user) return;
  try {
    await api(`/api/admin/users/${id}/approve`, { method: "POST" });
    user.adminVerified = true;
    user.active = true;
    showBanner(`✅ Approved ${user.email}. They can now log in.`, "success");
    renderUsers();
  } catch (error) {
    showBanner(`Could not approve user: ${error.message}`, "error");
  }
}

async function rejectUser(id) {
  const user = state.users.find(u => u.id === id);
  if (!user) return;
  const confirmed = window.confirm(`Reject/revoke access for ${user.email}?`);
  if (!confirmed) return;
  try {
    await api(`/api/admin/users/${id}/reject`, { method: "POST" });
    user.adminVerified = false;
    user.active = false;
    showBanner(`User ${user.email} access has been revoked.`, "info");
    renderUsers();
  } catch (error) {
    showBanner(`Could not reject user: ${error.message}`, "error");
  }
}

async function deleteUser(id) {
  const user = state.users.find(u => u.id === id);
  if (!user) return;
  const confirmed = window.confirm(`Delete user ${user.email}? This also removes all related data.`);
  if (!confirmed) return;
  try {
    await api(`/api/admin/users/${id}`, { method: "DELETE" });
    state.users = state.users.filter(u => u.id !== id);
    showBanner(`Deleted user ${user.email}.`, "success");
    renderUsers();
  } catch (error) {
    showBanner(`Could not delete user: ${error.message}`, "error");
  }
}

function bindEvents() {
  els.adminLogoutBtn.addEventListener("click", logout);
  els.adminSearchInput.addEventListener("input", (e) => {
    state.query = e.target.value || "";
    renderUsers();
  });
  document.body.addEventListener("click", (e) => {
    const approveId = e.target.getAttribute("data-user-approve");
    const rejectId = e.target.getAttribute("data-user-reject");
    const deleteId = e.target.getAttribute("data-user-delete");
    if (approveId) approveUser(Number(approveId));
    else if (rejectId) rejectUser(Number(rejectId));
    else if (deleteId) deleteUser(Number(deleteId));
  });
}

async function init() {
  if (!state.token || !state.isAdmin) {
    redirectToLogin();
    return;
  }
  bindEvents();
  await loadUsers();
}

init().catch((error) => {
  showBanner(error.message || "Could not load admin dashboard.", "error");
});
