# MyCare Healthcare Appointment Platform

Assessment implementation for a healthcare appointment workflow using Spring Boot, MySQL, RabbitMQ, a Python worker, JWT authentication, Swagger, and a Vite React UI.

## Features

- Register and login with JWT authentication.
- Fetch available 30 minute doctor slots between 09:00 and 17:30.
- Create and cancel appointments.
- Prevent duplicate active bookings with transactional checks and a database unique constraint.
- Store appointment timestamps, statuses, processing statuses, and history logs.
- Publish `appointment.created` events from Spring Boot to RabbitMQ.
- Consume events in a Python worker and mark notification processing as `PROCESSED` or `FAILED`.
- Swagger UI at `http://localhost:8080/swagger-ui.html`.
- Vite React UI at `http://localhost:5173/`.

## Local Requirements

- Java 17
- Maven wrapper from this repository
- MySQL 8+
- RabbitMQ
- Python 3.10+
- Node.js 18+

## MySQL Setup

Create the database manually or run `schema/schema.sql`.

```sql
create database if not exists mycare_assessment;
```

Default Spring Boot connection values:

```text
DB_URL=jdbc:mysql://localhost:3306/mycare_assessment?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=password
```

## RabbitMQ Setup

Run RabbitMQ locally on port `5672` with the default `guest/guest` account, or set:

```text
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

The application declares:

```text
Exchange: mycare.appointments
Queue: appointment.created
Routing key: appointment.created
```

## Run Spring Boot

From this folder:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Open:

- Swagger: `http://localhost:8080/swagger-ui.html`

The Spring Boot app also serves a small static fallback page at `http://localhost:8080/`.

## Run Vite React Frontend

From `frontend/`:

```bash
npm install
npm run dev
```

Open:

- UI: `http://localhost:5173/`
- Swagger: `http://localhost:8080/swagger-ui.html`

## Run Python Worker

From `worker/`:

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python worker.py
```

On Windows PowerShell:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python worker.py
```

Use the same MySQL/RabbitMQ environment variables as the Spring Boot service. The worker also supports:

```text
DB_HOST=localhost
DB_PORT=3306
DB_NAME=mycare_assessment
DB_USERNAME=root
DB_PASSWORD=password
```

## API Summary

Public:

- `POST /api/auth/register`
- `POST /api/auth/login`

Authenticated with `Authorization: Bearer <token>`:

- `GET /api/slots?doctorId=1&date=2026-06-25`
- `POST /api/appointments`
- `PATCH /api/appointments/{appointmentId}/cancel`
- `GET /api/appointments/me`

Example booking body:

```json
{
  "doctorId": 1,
  "slotStart": "2026-06-25T09:00:00"
}
```

## Assessment Notes

- Spring Boot owns synchronous user workflows and publishes appointment events.
- Python owns asynchronous notification processing.
- MySQL stores users, appointments, and logs.
- RabbitMQ provides service-to-service communication.
- The UI demonstrates registration, login, available slots, booking, cancellation, and processing status.
