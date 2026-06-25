import React, { FormEvent, useEffect, useMemo, useState } from "react";
import { createRoot } from "react-dom/client";
import { CalendarDays, LogOut, RefreshCcw, Stethoscope, XCircle } from "lucide-react";
import "./styles.css";

type Session = {
  token: string;
  userId: number;
  fullName: string;
  email: string;
};

type Slot = {
  start: string;
  end: string;
  available: boolean;
};

type Appointment = {
  id: number;
  doctorId: number;
  slotStart: string;
  slotEnd: string;
  status: "BOOKED" | "CANCELLED";
  processingStatus: "PENDING" | "PROCESSED" | "FAILED";
};

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";

function App() {
  const [session, setSession] = useState<Session | null>(() => {
    const raw = localStorage.getItem("mycareSession");
    return raw ? JSON.parse(raw) : null;
  });
  const [mode, setMode] = useState<"login" | "register">("login");
  const [status, setStatus] = useState("Ready");
  const [doctorId, setDoctorId] = useState(1);
  const [date, setDate] = useState(() => new Date(Date.now() + 86400000).toISOString().slice(0, 10));
  const [slots, setSlots] = useState<Slot[]>([]);
  const [appointments, setAppointments] = useState<Appointment[]>([]);

  const statusTone = useMemo(() => {
    if (status.includes("successfully") || status.includes("loaded")) return "success";
    if (status.includes("failed") || status.includes("already")) return "danger";
    return "neutral";
  }, [status]);

  useEffect(() => {
    if (session) {
      localStorage.setItem("mycareSession", JSON.stringify(session));
      loadAppointments(session.token);
    }
  }, [session]);

  async function request<T>(path: string, options: RequestInit = {}, token = session?.token): Promise<T> {
    const response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers
      }
    });
    if (!response.ok) {
      const body = await response.json().catch(() => ({}));
      throw new Error(body.message ?? "Request failed");
    }
    return response.json();
  }

  async function submitAuth(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      fullName: String(form.get("fullName") ?? ""),
      email: String(form.get("email") ?? ""),
      password: String(form.get("password") ?? "")
    };

    try {
      setStatus(mode === "register" ? "Creating account..." : "Signing in...");
      const data = await request<Session>(`/api/auth/${mode}`, {
        method: "POST",
        body: JSON.stringify(mode === "register" ? payload : { email: payload.email, password: payload.password })
      }, undefined);
      setSession(data);
      setStatus("Signed in successfully");
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Authentication failed");
    }
  }

  async function fetchSlots(event?: FormEvent) {
    event?.preventDefault();
    try {
      setStatus("Fetching available slots...");
      const data = await request<Slot[]>(`/api/slots?doctorId=${doctorId}&date=${date}`);
      setSlots(data);
      setStatus("Available slots loaded");
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Slot lookup failed");
    }
  }

  async function bookSlot(start: string) {
    try {
      setStatus("Booking appointment...");
      await request<Appointment>("/api/appointments", {
        method: "POST",
        body: JSON.stringify({ doctorId, slotStart: start })
      });
      setStatus("Appointment booked successfully. Processing notification event...");
      await loadAppointments();
      await fetchSlots();
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Booking failed");
    }
  }

  async function cancelAppointment(id: number) {
    try {
      setStatus("Cancelling appointment...");
      await request<Appointment>(`/api/appointments/${id}/cancel`, { method: "PATCH" });
      setStatus("Appointment cancelled");
      await loadAppointments();
      await fetchSlots();
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Cancellation failed");
    }
  }

  async function loadAppointments(token = session?.token) {
    if (!token) return;
    const data = await request<Appointment[]>("/api/appointments/me", {}, token);
    setAppointments(data);
  }

  function logout() {
    localStorage.removeItem("mycareSession");
    setSession(null);
    setAppointments([]);
    setSlots([]);
    setStatus("Signed out");
  }

  return (
    <main className="app-shell">
      <aside className="auth-pane">
        <div className="brand-row">
          <Stethoscope size={28} />
          <div>
            <h1>MyCare</h1>
            <p>Healthcare appointments</p>
          </div>
        </div>

        <div className="segmented">
          <button className={mode === "login" ? "active" : ""} onClick={() => setMode("login")}>Login</button>
          <button className={mode === "register" ? "active" : ""} onClick={() => setMode("register")}>Register</button>
        </div>

        <form onSubmit={submitAuth} className="stack">
          {mode === "register" && <input name="fullName" placeholder="Full name" required />}
          <input name="email" type="email" placeholder="Email" required />
          <input name="password" type="password" placeholder="Password" minLength={8} required />
          <button type="submit">{mode === "register" ? "Create account" : "Login"}</button>
        </form>
      </aside>

      <section className="workspace">
        <header className="topbar">
          <div>
            <p>{session ? `${session.fullName} (${session.email})` : "Not signed in"}</p>
            <h2>Appointment workflow</h2>
          </div>
          <button className="icon-action" onClick={logout} aria-label="Logout" title="Logout">
            <LogOut size={18} />
          </button>
        </header>

        <form className="booking-form" onSubmit={fetchSlots}>
          <label>
            Doctor
            <input type="number" min={1} value={doctorId} onChange={(event) => setDoctorId(Number(event.target.value))} />
          </label>
          <label>
            Date
            <input type="date" value={date} onChange={(event) => setDate(event.target.value)} />
          </label>
          <button type="submit">
            <RefreshCcw size={16} />
            Fetch slots
          </button>
        </form>

        <div className={`status ${statusTone}`}>{status}</div>

        <section>
          <h3>Available slots</h3>
          <div className="slot-grid">
            {slots.map((slot) => (
              <article className="slot" key={slot.start}>
                <strong>{time(slot.start)} - {time(slot.end)}</strong>
                <span className={slot.available ? "pill open" : "pill booked"}>{slot.available ? "Available" : "Booked"}</span>
                <button disabled={!slot.available || !session} onClick={() => bookSlot(slot.start)}>Book</button>
              </article>
            ))}
          </div>
        </section>

        <section>
          <h3>Your appointments</h3>
          <div className="appointment-list">
            {appointments.length === 0 && <p className="empty">No appointments yet</p>}
            {appointments.map((appointment) => (
              <article className="appointment" key={appointment.id}>
                <CalendarDays size={20} />
                <div>
                  <strong>Doctor {appointment.doctorId}</strong>
                  <p>{dateTime(appointment.slotStart)}</p>
                  <span className="pill">Appointment: {appointment.status}</span>
                  <span className="pill">Notification: {appointment.processingStatus}</span>
                </div>
                <button
                  className="icon-action"
                  disabled={appointment.status === "CANCELLED"}
                  onClick={() => cancelAppointment(appointment.id)}
                  aria-label="Cancel appointment"
                  title="Cancel appointment"
                >
                  <XCircle size={18} />
                </button>
              </article>
            ))}
          </div>
        </section>
      </section>
    </main>
  );
}

function time(value: string) {
  return new Date(value).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

function dateTime(value: string) {
  return new Date(value).toLocaleString([], { dateStyle: "medium", timeStyle: "short" });
}

createRoot(document.getElementById("root")!).render(<App />);
