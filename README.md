# UnitedAir — AI Airline Assistant Platform

An enterprise full-stack airline assistant and operations platform built with **Java 21 + Spring Boot 3.5 + Spring AI (Gemini + MariaDB VectorStore + MCP)** and **React 18 + TypeScript + Vite + Tailwind CSS v4**.

---

## Architecture

- **`backend/`** — Spring Boot multi-agent backend (`united-air`) + domain Knowledge Base policies (`UnitedAir docs/KB/`):
  - **Multi-Agent Pipeline**: `LlmIntentAgent` → `RoutingAgent` → `OrchestratorAgent` coordinating `ToolsAgent` (live booking, flight search, check-in, escalation tools), `DBAgent` (MariaDB MCP SQL analytics), and `KnowledgeAgent` (RAG via MariaDB `VECTOR` similarity search) → `SynthesisAgent`.
  - **Responsible AI Guardrails**: Prompt-injection detection (`InjectionDetector`), PII redaction (`PiiRedactionService`), content safety filtering (`ContentSafetyFilter`), bias checks (`BiasChecker`), Resilience4j rate limiting, and session/tool audit trails.
  - **Role-Based Access Control (JWT HS256)**: `PASSENGER`, `AIRLINE_STAFF`, and `ADMIN` roles across chat, bookings, flight/seat management, escalations, audit logs, and KB document ingestion (PDF, DOCX, Markdown).
- **`frontend/`** — React + TypeScript + Vite web application:
  - Role-aware navigation shell (`Assistant`, `My Bookings`, `Booking Management`, `Flight Management`, `Escalations`, `Audit Trail`, `Knowledge Base`, `User Management`, `System Status`).
  - Sync & SSE streaming chat with Markdown rendering, KB citations, tool badges, and follow-up prompt chips.
  - Automatic in-browser mock fallback when the backend is unreachable.

---

## Quick Start

### 1. Database (MariaDB)

Create and seed the `unitedAir` database from `backend/united-air/src/main/resources/sql/`:

```bash
cd backend/united-air/src/main/resources/sql
mariadb -u root -p < "1. unitedAir.sql"
mariadb -u root -p unitedAir < "2. flights.sql"
mariadb -u root -p unitedAir < "3. seats.sql"
mariadb -u root -p unitedAir < "4. bookings-users.sql"
mariadb -u root -p unitedAir < "5. escalations.sql"
mariadb -u root -p unitedAir < "6. kb.sql"
```

### 2. Backend (`backend/united-air`)

Requires **Java 21**, **MariaDB**, and a **Gemini API key**.

Create `backend/united-air/.env`:

```env
GEMINI_API_KEY=your-google-genai-api-key
DB_USERNAME=root
DB_PASSWORD=root
JWT_SECRET=replace-with-a-32-plus-character-secret-key
```

Run tests and start the server:

```bash
cd backend/united-air
./mvnw test
./mvnw spring-boot:run
```

Backend runs on `http://localhost:8080` (Swagger UI at `/swagger-ui.html`).

### 3. Frontend (`frontend`)

```bash
cd frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:5173`.

---

## Default Accounts

| Role | Username | Password |
| :--- | :--- | :--- |
| Passenger | `vishesh.passenger` | `password123` |
| Airline Staff | `airline.staff` | `password123` |
| Admin | `admin.user` | `password123` |

---

## Knowledge Base Policies (`backend/UnitedAir docs/KB/`)

1. `KB_01_Flight_Booking_And_Search.md`
2. `KB_02_Check_In_Boarding_And_Travel_Documents.md`
3. `KB_03_Baggage_Policy_And_Handling.md`
4. `KB_04_Cancellation_Refund_And_Rescheduling.md`
5. `KB_05_Seat_Selection_Fare_Classes_And_Pricing.md`
6. `KB_06_Special_Services_Assistance_And_FFP.md`
7. `KB_07_Airline_Staff_Operations_And_Compliance.md`
8. `KB_08_Dispute_Resolution_Service_Support.md`
