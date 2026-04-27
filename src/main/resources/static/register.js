const BACKEND_ORIGIN = "";
const TOKEN_KEY = "habitflow_token";

let pendingEmail = "";
let pendingName = "";

const els = {
  step1: document.getElementById("step1"),
  step2: document.getElementById("step2"),
  step3: document.getElementById("step3"),
  nameInput: document.getElementById("registerNameInput"),
  emailInput: document.getElementById("registerEmailInput"),
  sendOtpBtn: document.getElementById("sendOtpBtn"),
  step1Msg: document.getElementById("step1Message"),
  otpInput: document.getElementById("otpInput"),
  verifyBtn: document.getElementById("verifyOtpBtn"),
  resendBtn: document.getElementById("resendOtpBtn"),
  step2Msg: document.getElementById("step2Message"),
  sentToEmail: document.getElementById("sentToEmail"),
  previewName: document.getElementById("authPreviewName"),
};

async function post(path, body) {
  const res = await fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  return { status: res.status, ok: res.ok || res.status === 202, data };
}

function showMsg(el, text, type) {
  el.textContent = text;
  el.className = "info-banner " + (
    type === "error"   ? "error-banner"   :
    type === "success" ? "success-banner" : "pending-banner"
  );
}

function setBtn(btn, loading, label) {
  btn.disabled = loading;
  btn.textContent = loading ? "Please wait…" : label;
}

async function sendOtp(isResend) {
  const name  = isResend ? pendingName  : els.nameInput.value.trim();
  const email = isResend ? pendingEmail : els.emailInput.value.trim();
  const msgEl = isResend ? els.step2Msg : els.step1Msg;
  const btn   = isResend ? els.resendBtn : els.sendOtpBtn;
  const label = isResend ? "Resend code" : "Send Verification Code";

  if (!isResend) {
    if (!name)  { showMsg(els.step1Msg, "Please enter your full name.", "error"); return; }
    if (!email || !/\S+@\S+\.\S+/.test(email)) {
      showMsg(els.step1Msg, "Please enter a valid email.", "error"); return;
    }
  }

  setBtn(btn, true, label);
  try {
    const { ok, data } = await post("/api/auth/send-otp", { name, email });
    if (!ok) { showMsg(msgEl, data.message || "Failed to send OTP.", "error"); return; }

    if (!isResend) {
      pendingName  = name;
      pendingEmail = email;
      els.step1.style.display = "none";
      els.step2.style.display = "block";
      els.sentToEmail.textContent = email;
    } else {
      showMsg(els.step2Msg, "A new code has been sent to " + pendingEmail, "success");
    }
  } catch (e) {
    showMsg(msgEl, "Network error. Please try again.", "error");
  } finally {
    setBtn(btn, false, label);
  }
}

async function verifyOtp() {
  const otp = els.otpInput.value.trim();
  if (!otp || otp.length !== 6) {
    showMsg(els.step2Msg, "Please enter the 6-digit code.", "error"); return;
  }

  setBtn(els.verifyBtn, true, "Verify & Create Account");
  try {
    const { status, ok, data } = await post("/api/auth/verify-otp", { email: pendingEmail, otp });

    if (!ok && status !== 202) {
      showMsg(els.step2Msg, data.message || "Verification failed.", "error"); return;
    }

    if (status === 202 || data.pending) {
      els.step2.style.display = "none";
      els.step3.style.display = "block";
    } else if (data.token) {
      localStorage.setItem(TOKEN_KEY, data.token);
      window.location.href = "/app.html";
    }
  } catch (e) {
    showMsg(els.step2Msg, "Network error. Please try again.", "error");
  } finally {
    setBtn(els.verifyBtn, false, "Verify & Create Account");
  }
}

els.nameInput.addEventListener("input", () => {
  els.previewName.textContent = els.nameInput.value.trim() || "You";
});
els.sendOtpBtn.addEventListener("click", () => sendOtp(false));
els.verifyBtn.addEventListener("click", verifyOtp);
els.resendBtn.addEventListener("click", () => sendOtp(true));
els.otpInput.addEventListener("keydown", (e) => { if (e.key === "Enter") verifyOtp(); });
els.otpInput.addEventListener("input", () => {
  els.otpInput.value = els.otpInput.value.replace(/\D/g, "").slice(0, 6);
});
