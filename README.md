# UnitedAir — AI Airline Assistant & Operations Platform

**UnitedAir** is a full-stack airline assistant and operations platform pairing an orchestrated **multi-agent Spring AI backend** (with multi-provider LLM failover, MariaDB native vector search, and MCP SQL tooling) with a **role-aware React 18 cockpit** for passengers, airline staff, and administrators.

---

## Platform Showcase

<video src="assets/unitedair-showcase.mp4" controls width="100%"></video>

> [Watch / Download the full walkthrough (`assets/unitedair-showcase.mp4`)](assets/unitedair-showcase.mp4)

What the demo covers end-to-end:
- **Passenger Copilot**: Role sign-in, live flight status (`UA101`) & `PNR001` booking tools, word-by-word SSE streaming answers with ranked Knowledge Base citations, automated support escalation creation, RAI prompt-injection defense, notification popovers, and contextual **Ask assistant** handoff from **My Bookings**.
- **Staff Operations**: Multi-flight schedule queries, **Flight Management** search & **Manage Seats** cabin/fare inventory, **Booking Management** lookup, live **Escalations** table + detail drawer, and persisted **Audit Trail** logs.
- **Admin Governance**: Real-time **Knowledge Base** PDF ingestion into MariaDB `VectorStore` (+ document deletion governance), **User Management** analytics, **System Status** probes (`API`, `MariaDB Vector Store`, `Assistant / LLM`), and configurable workspace/developer toggles.

---

## Key Capabilities

### Multi-Agent AI Pipeline (`backend/united-air`)
- **Orchestrated Reasoning (`OrchestratorAgent`)**:
  - `LlmIntentAgent` classifies user intent and confidence.
  - `RoutingAgent` selects the optimal execution path (`SINGLE`, `PARALLEL`, `TOOLS_THEN_KNOWLEDGE`, `KNOWLEDGE_THEN_TOOLS`).
  - Coordinates `ToolsAgent` (live booking, flight status, check-in, and support escalation tools), `DBAgent` (MariaDB stdio MCP database analytics), and `KnowledgeAgent` (cosine-similarity RAG over MariaDB `VECTOR` embeddings).
  - `PiiRedactionService` scrubs sensitive passenger fields before forwarding tool output to `KnowledgeAgent`, and `SynthesisAgent` merges tool outputs and cited policies.
- **Multi-Provider LLM Failover (`MultiProviderChatModel`)**:
  - Primary `@Bean @Primary ChatModel` supporting ordered automatic failover configured via `app.ai.providers` (e.g., `gemini,openai` — combining Google GenAI Gemini with OpenAI-compatible endpoints such as Groq) while preserving `ToolCallingChatOptions`.
- **Responsible AI & Operational Safeguards**:
  - Dedicated guardrails (`InjectionDetector`, `PiiRedactionService`, `ContentSafetyFilter`, `BiasChecker`), JWT HS256 RBAC (`PASSENGER`, `AIRLINE_STAFF`, `ADMIN`), API & Resilience4j rate limiting (`llmLimiter`, `embeddingLimiter`), and persisted conversation/tool audit logs.
- **Dynamic Knowledge Ingestion (`KBController` / `KBService`)**:
  - Admin endpoints to ingest **PDF**, **DOCX**, and **Markdown** (`.md`) policy files into chunked 1536-dimension embeddings backed by MariaDB `VectorStore`, with document inventory tracking and deletion.

### Web Workspace (`frontend`)
- Built with **React 18**, **TypeScript**, **Vite**, **Tailwind CSS v4**, **TanStack Query**, **Zustand**, **Radix UI**, and **Recharts**.
- **Role-Based Navigation**:
  - **Passenger**: `Assistant` (Standard & SSE `Stream` modes, ranked citations, copy/regenerate actions, follow-up chips), `My Bookings` (trip metrics & contextual `Ask assistant` handoff), `Settings`.
  - **Airline Staff**: `Flight Management` (lifecycle CRUD, status updates, cabin seat map), `Booking Management`, `Escalations` queue + slide-over drawer, `Audit Trail`.
  - **Administrator**: `Knowledge Base` (dropzone PDF/DOCX/MD upload, chunk/status metrics, deletion confirmation), `User Management` (role chart & conversation trends), `System Status`.
- **Visual Themes**: Supports `UnitedAir Light`, `UnitedAir Dark`, `Midnight Ops`, and `Runway Sand`, plus streaming, notification, and developer debug toggles in **Settings**.

---

## Architecture Overview

```text
React 18 UI ──► ChatController (/api/chat, /api/chat/async SSE)
                      │
                      ├──► RAI Guardrails (Injection · PII · Content Safety)
                      └──► LlmIntentAgent ──► RoutingAgent ──► OrchestratorAgent
                                                                     │
                      ┌──────────────────────────────────────────────┼───────────────────────────────────────┐
                      ▼                                              ▼                                       ▼
                 ToolsAgent                                    DBAgent (MCP)                          KnowledgeAgent
       (Flights · Bookings · Escalations)                  (MariaDB SQL Queries)               (MariaDB VectorStore RAG)
                      │                                              │                                       │
                      └──────────────────────────────────────────────┴───────────────────────────────────────┘
                                                                     ▼
                                                              SynthesisAgent ──► MultiProviderChatModel (Gemini ↔ OpenAI/Groq)
```

---

## Project Structure

```text
.
├── assets/
│   └── unitedair-showcase.mp4      # Recorded platform walkthrough
├── backend/
│   ├── united-air/                 # Spring Boot 3.5 multi-agent API + MCP + VectorStore
│   └── UnitedAir docs/KB/          # Seed domain policy markdown corpus (KB_01 .. KB_08)
└── frontend/                       # React 18 + TypeScript + Vite client application
```

---

## Quick Start

### 1. Database (MariaDB 11.7+ with `VECTOR` support)

Seed the `unitedAir` database using scripts in `backend/united-air/src/main/resources/sql/`:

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

Requires **Java 21**, **MariaDB**, and an AI provider key (**Gemini** and/or an **OpenAI-compatible / Groq** endpoint).

Create `backend/united-air/.env`:

```env
# Primary + failover provider order
AI_PROVIDERS=gemini,openai

# Google GenAI (also used for 1536-dim embeddings)
GEMINI_API_KEY=your-google-genai-api-key
GEMINI_CHAT_MODEL=gemini-3.5-flash-lite

# Optional secondary OpenAI-compatible provider (e.g. Groq or OpenAI)
OPENAI_API_KEY=your-openai-or-groq-api-key
OPENAI_BASE_URL=https://api.openai.com
OPENAI_CHAT_MODEL=gpt-4o-mini

# Database & Auth
DB_USERNAME=root
DB_PASSWORD=root
JWT_SECRET=replace-with-a-32-plus-character-secret-key
```

Run tests and start the API (`http://localhost:8080`, Swagger UI at `/swagger-ui.html`):

```bash
cd backend/united-air
./mvnw test
./mvnw spring-boot:run
```

### 3. Frontend (`frontend`)

```bash
cd frontend
npm install
npm test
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

## Seeded Knowledge Base Policies (`backend/UnitedAir docs/KB/`)

1. `KB_01_Flight_Booking_And_Search.md`
2. `KB_02_Check_In_Boarding_And_Travel_Documents.md`
3. `KB_03_Baggage_Policy_And_Handling.md`
4. `KB_04_Cancellation_Refund_And_Rescheduling.md`
5. `KB_05_Seat_Selection_Fare_Classes_And_Pricing.md`
6. `KB_06_Special_Services_Assistance_And_FFP.md`
7. `KB_07_Airline_Staff_Operations_And_Compliance.md`
8. `KB_08_Dispute_Resolution_Service_Support.md`

---

## Verification

- **Backend**: `./mvnw test` (`220` JUnit tests covering agents, controllers, security, guardrails, services, tools, KB ingestion, and multi-provider failover)
- **Frontend**: `npm test` (`10` Vitest tests across API client, markdown renderer, and route guards)
