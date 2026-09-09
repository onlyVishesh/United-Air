# UnitedAir — AI Assistant Platform

A production-quality, enterprise-grade React frontend for an airline AI assistant, supporting **Passenger**, **Airline Staff**, and **Admin** workflows. Built to look and feel like a real commercial SaaS product.

> **Note on the backend:** This app integrates with the UnitedAir REST API (`VITE_API_BASE_URL`, default `http://localhost:8080`). When the backend is unreachable, the app **transparently falls back to a full in-browser mock backend** so every feature is explorable end-to-end without a running server. Real HTTP error responses (401/403/4xx/5xx) are always honored.

---

## Tech Stack

| Concern | Choice |
|---|---|
| Framework | React 18 + TypeScript (strict) |
| Build | Vite |
| Styling | Tailwind CSS v4 + design tokens (`src/styles/theme.css`) |
| Routing | React Router v7 (data router) |
| Server state | TanStack React Query |
| Client/UI state | Zustand (`auth`, `ui`, `chat` stores) |
| Forms & validation | react-hook-form + zod |
| HTTP | Axios (with auth + 401/403 interceptors) |
| Markdown | react-markdown + remark-gfm + rehype-highlight |
| Charts | Recharts |
| Animation | Motion (Framer Motion) |
| UI primitives | Radix UI / shadcn-style components |
| Testing | Vitest + Testing Library |

---

## Getting Started

```bash
# 1. Install dependencies
pnpm install

# 2. Configure environment
cp .env.example .env         # then edit VITE_API_BASE_URL if needed

# 3. Run the dev server
pnpm dev

# 4. Run the test suite
pnpm test

# 5. Type-check / lint / format
pnpm typecheck
pnpm lint
pnpm format

# 6. Production build
pnpm build
```

### Environment

```
VITE_API_BASE_URL=http://localhost:8080
```

---

## Role-Based Test Credentials

Use these accounts (they also power the mock backend). On the login screen you can click a demo card to auto-fill.

| Role | Username | Password |
|------|----------|----------|
| Passenger | `passenger` | `passenger123` |
| Airline Staff | `staff` | `staff123` |
| Admin | `admin` | `admin123` |

You can also **register** a new account and pick any role.

---

## Information Architecture

**Public**
- `/login`, `/register`, `/forgot-password` (UI-only), `/unauthorized`, `/status`

**Protected app shell (role-aware sidebar + topbar + breadcrumbs)**
- `/app/chat` — core assistant dashboard (all roles)
- `/app/bookings` — Passenger: my bookings
- `/app/escalations` — Staff/Admin: list, filter, detail drawer
- `/app/audit` — Staff/Admin: audit lookup + delete by session
- `/app/admin/kb` — Admin: KB ingest / inventory / delete
- `/app/admin/users` — Admin: user directory scaffold + analytics
- `/app/settings` — profile, theme, session, sign out

Guards: `ProtectedRoute` (auth) and `RoleGuard` (role) — see `src/app/components/layout/guards.tsx`.

---

## Backend API Integration

All endpoints are centralized in `src/services/endpoints.ts` and consumed via `src/services/api.ts`.

| Endpoint | Used by |
|---|---|
| `POST /api/auth/register` | Register |
| `POST /api/auth/login` | Login |
| `GET /api/health` | System status |
| `POST /api/chat` | Chat dashboard |
| `GET /api/bookings/my` | Bookings |
| `GET/DELETE /api/audit/{sessionId}` | Audit trail |
| `GET /api/escalations?status=&issueType=&passengerUserId=&pnr=` | Escalations |
| `POST /api/kb/ingest` (multipart) | KB ingest |
| `GET /api/kb/documents` | KB inventory |
| `DELETE /api/kb/documents/{documentId}` | KB delete |

**Auth:** JWT sent as `Authorization: Bearer <token>`.
**Global handling:** a `401` clears the session and redirects to `/login`; a `403` redirects to `/unauthorized`.

### Token storage & security tradeoff
The JWT is held **in memory** (primary) and mirrored to **sessionStorage** so a page refresh keeps the session without persisting across browser restarts. This is more XSS-exposed than an HttpOnly cookie but avoids requiring backend cookie support. For production, prefer **HttpOnly + SameSite refresh cookies**. See `src/services/apiClient.ts`.

---

## Chat Dashboard (highlights)

- Conversation list with new/select/delete + session-scoped `sessionId`
- Role-aware suggested prompts and follow-up chips
- Assistant output rendered as **markdown** (headings, lists, tables, code with syntax highlighting, links)
- Citations list, tools-used chips, escalation banner
- Copy, regenerate, clear-session, stop-generation, optimistic pending bubble
- Dev-mode debug panel (toggle in Settings)

Request body: `{ sessionId, message }` → response mapped to `answer, citations, followUpQuestions, toolsUsed, timestamp, escalated`.

---

## Preview Notes (what to look at)

- **Login / Register** — split-screen brand panel with animated highlights; demo-account quick-fill.
- **Chat dashboard** — empty state with prompt cards → send a message like *"What's my baggage allowance?"* to see markdown, a table, citations and follow-ups.
- **Bookings** (passenger) — boarding-pass style flight cards with status pills.
- **Escalations** (staff) — filterable data table + detail drawer.
- **Audit** (staff) — session lookup → timeline; click **Load sample**.
- **Admin KB** — drag-and-drop ingest form + inventory table + delete confirmation + ingestion timeline + stats.
- **Status** — live health of backend components.
- Toggle **dark mode** from the topbar; resize to see full responsiveness.

---

## Tests

```bash
pnpm test
```

Covers the acceptance-critical seams:
- **Auth guard** (`src/app/components/layout/guards.test.tsx`) — unauth → login, role mismatch → unauthorized, admin allowed.
- **Markdown renderer** (`src/app/components/common/MarkdownRenderer.test.tsx`) — headings, GFM tables, safe links.
- **API client interceptor** (`src/services/apiClient.test.ts`) — network-error detection & error-message extraction.

---

## QA Checklist (backend API coverage)

- [x] Login / Register integrated (`/api/auth/*`) with JWT + role storage
- [x] Chat integrated (`/api/chat`) with markdown rendering
- [x] Bookings integrated (`/api/bookings/my`)
- [x] Audit lookup + delete integrated (`/api/audit/{sessionId}`)
- [x] Escalations list + filters integrated (`/api/escalations`)
- [x] KB ingest / list / delete integrated (`/api/kb/*`)
- [x] Health integrated (`/api/health`)
- [x] Global 401 → login and 403 → unauthorized handling
- [x] Role-based route guards for Passenger / Staff / Admin
- [x] Empty, error, loading (skeleton) and no-data states throughout
- [x] Responsive across mobile / tablet / desktop
- [x] Accessible: focus rings, ARIA labels, keyboard navigation

---

## Project Structure

```
src/
  app/
    components/{common,layout,ui,figma}   # reusable + layout + design system
    providers/                            # React Query + Toaster
    routes.tsx                            # data router
    App.tsx                               # RouterProvider entry
  features/
    auth/ chat/ bookings/ audit/ escalations/ admin-kb/ admin-users/ settings/ status/ misc/
  services/    # apiClient, endpoints, api (real+mock), mockServer
  hooks/       # React Query hooks
  store/       # authStore, uiStore, chatStore
  types/       # domain types
  styles/      # tokens, fonts, globals
  test/        # test setup
```
