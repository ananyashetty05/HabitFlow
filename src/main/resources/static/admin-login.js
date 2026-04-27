const BACKEND_ORIGIN = "";
const TOKEN_KEY = "habitflow_token";
const ADMIN_FLAG_KEY = "habitflow_is_admin";

const els = {
  form: document.getElementById("adminLoginForm"),
  emailInput: document.getElementById("adminEmailInput"),
  message: document.getElementById("adminMessage"),
};

function showMessage(message) {
  els.message.textContent = message;
  els.message.classList.remove("hidden");
}

async function api(path, options = {}) {
  const response = await fetch(`${BACKEND_ORIGIN}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    ...options,
  });

  if (!response.ok) {
    const text = await response.text();
    let message = text;
    try {
      message = JSON.parse(text).message || text;
    } catch (_) {
      // Keep raw text when the response is not JSON.
    }
    throw new Error(message || `Request failed: ${response.status}`);
  }

  if (response.status === 204) {
    return null;
  }

  return response.json();
}

async function loginAsAdmin(event) {
  event.preventDefault();
  const email = els.emailInput.value.trim();

  if (!email) {
    showMessage("Enter the configured admin email to continue.");
    return;
  }

  try {
    const auth = await api("/api/auth/admin-login", {
      method: "POST",
      body: JSON.stringify({ email }),
    });

    localStorage.setItem(TOKEN_KEY, auth.token);
    localStorage.setItem(ADMIN_FLAG_KEY, "true");
    window.location.href = "/admin.html";
  } catch (error) {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ADMIN_FLAG_KEY);
    showMessage(`Admin login failed: ${error.message}`);
  }
}

function init() {
  els.form.addEventListener("submit", loginAsAdmin);
}

init();
