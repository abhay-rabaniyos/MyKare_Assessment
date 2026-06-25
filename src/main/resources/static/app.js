const state = {
  token: localStorage.getItem("mycareToken"),
  user: JSON.parse(localStorage.getItem("mycareUser") || "null"),
  mode: "login",
};

const authForm = document.querySelector("#auth-form");
const authPanel = document.querySelector(".auth-panel");
const authSubmit = document.querySelector("#auth-submit");
const userLabel = document.querySelector("#user-label");
const statusBox = document.querySelector("#status");
const slotsBox = document.querySelector("#slots");
const appointmentsBox = document.querySelector("#appointments");
const dateInput = document.querySelector("#date");

dateInput.valueAsDate = new Date(Date.now() + 24 * 60 * 60 * 1000);

document.querySelectorAll("[data-auth-tab]").forEach((button) => {
  button.addEventListener("click", () => {
    state.mode = button.dataset.authTab;
    document.querySelectorAll("[data-auth-tab]").forEach((tab) => tab.classList.toggle("active", tab === button));
    authPanel.classList.toggle("register-mode", state.mode === "register");
    authSubmit.textContent = state.mode === "register" ? "Register" : "Login";
  });
});

authForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  setStatus(state.mode === "register" ? "Creating account..." : "Signing in...");
  const payload = {
    email: authForm.email.value,
    password: authForm.password.value,
  };
  if (state.mode === "register") {
    payload.fullName = authForm.fullName.value;
  }
  const data = await api(`/api/auth/${state.mode}`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
  state.token = data.token;
  state.user = { fullName: data.fullName, email: data.email, userId: data.userId };
  localStorage.setItem("mycareToken", state.token);
  localStorage.setItem("mycareUser", JSON.stringify(state.user));
  setStatus("Signed in successfully");
  renderSession();
  loadAppointments();
});

document.querySelector("#logout").addEventListener("click", () => {
  localStorage.clear();
  state.token = null;
  state.user = null;
  renderSession();
  appointmentsBox.innerHTML = "";
  slotsBox.innerHTML = "";
  setStatus("Signed out");
});

document.querySelector("#slot-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  setStatus("Fetching available slots...");
  const doctorId = document.querySelector("#doctorId").value;
  const date = dateInput.value;
  const slots = await api(`/api/slots?doctorId=${doctorId}&date=${date}`);
  slotsBox.innerHTML = slots.map((slot) => `
    <article class="slot">
      <strong>${formatTime(slot.start)} - ${formatTime(slot.end)}</strong>
      <div class="badge">${slot.available ? "Available" : "Booked"}</div>
      <button ${slot.available && state.token ? "" : "disabled"} data-book="${slot.start}">Book</button>
    </article>
  `).join("");
  setStatus("Available slots loaded");
});

slotsBox.addEventListener("click", async (event) => {
  const start = event.target.dataset.book;
  if (!start) return;
  setStatus("Booking appointment...");
  await api("/api/appointments", {
    method: "POST",
    body: JSON.stringify({ doctorId: Number(document.querySelector("#doctorId").value), slotStart: start }),
  });
  setStatus("Appointment booked successfully. Processing notification event...");
  await loadAppointments();
});

appointmentsBox.addEventListener("click", async (event) => {
  const id = event.target.dataset.cancel;
  if (!id) return;
  setStatus("Cancelling appointment...");
  await api(`/api/appointments/${id}/cancel`, { method: "PATCH" });
  setStatus("Appointment cancelled");
  await loadAppointments();
});

async function loadAppointments() {
  if (!state.token) return;
  const appointments = await api("/api/appointments/me");
  appointmentsBox.innerHTML = appointments.map((appointment) => `
    <article class="appointment">
      <strong>Doctor ${appointment.doctorId}</strong>
      <p>${formatDateTime(appointment.slotStart)}</p>
      <span class="badge">Appointment: ${appointment.status}</span>
      <span class="badge">Notification: ${appointment.processingStatus}</span>
      <button ${appointment.status === "CANCELLED" ? "disabled" : ""} data-cancel="${appointment.id}">Cancel</button>
    </article>
  `).join("") || `<p class="muted">No appointments yet</p>`;
}

async function api(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}),
      ...(options.headers || {}),
    },
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    setStatus(body.message || "Request failed");
    throw new Error(body.message || response.statusText);
  }
  return response.status === 204 ? null : response.json();
}

function renderSession() {
  userLabel.textContent = state.user ? `${state.user.fullName} (${state.user.email})` : "Not signed in";
}

function setStatus(message) {
  statusBox.textContent = message;
}

function formatTime(value) {
  return new Date(value).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

function formatDateTime(value) {
  return new Date(value).toLocaleString([], { dateStyle: "medium", timeStyle: "short" });
}

renderSession();
loadAppointments();
