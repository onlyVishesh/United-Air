import { useUiStore } from "../store/uiStore";
import type {
  AddFlightSeatRequest,
  AuditEntry,
  AuthResponse,
  Booking,
  ChatRequest,
  ChatResponse,
  Citation,
  ConversationMetric,
  Escalation,
  EscalationFilters,
  FlightCreateRequest,
  FlightRecord,
  FlightSeat,
  HealthStatus,
  KbDocument,
  KbIngestRequest,
  LoginRequest,
  ManagedBooking,
  RemoveFlightSeatRequest,
  RegisterRequest,
  Role,
  UpdateFlightStatusRequest,
  UpdateBookingStatusRequest,
  UpdateEscalationStatusRequest,
  UserSummary,
} from "../types";
import { API_BASE_URL, apiClient, getAuthToken } from "./apiClient";
import { ENDPOINTS } from "./endpoints";

/**
 * Thin, typed wrapper over the UnitedAir backend. Every call hits the real API.
 * Response normalization (e.g. flattening follow-up questions) happens here so
 * the UI layer works with clean, predictable shapes.
 */

/** Backend returns followUpQuestions as [{ question }] or plain strings. Flatten to string[]. */
function normalizeFollowUps(raw: unknown): string[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .map((q) =>
      typeof q === "string"
        ? q
        : ((q as { question?: string })?.question ?? ""),
    )
    .filter((q): q is string => Boolean(q));
}

function normalizeCitations(raw: unknown): Citation[] {
  if (!Array.isArray(raw)) return [];
  return raw.map((c) => {
    const src = c as Partial<Citation> & Record<string, unknown>;
    return {
      pageNumber: Number(src.pageNumber ?? 0),
      fileName: String(src.fileName ?? src.documentName ?? "Knowledge Base"),
      excerpt: String(src.excerpt ?? src.section ?? ""),
      score: Number(src.score ?? 0),
    };
  });
}

function normalizeChat(raw: Record<string, unknown>): ChatResponse {
  const tools = Array.isArray(raw.toolsUsed)
    ? (raw.toolsUsed as unknown[])
        .map((t) => String(t ?? "").trim())
        .filter((t) => t.length > 0)
    : [];
  const seen = new Set<string>();
  const uniqueTools: string[] = [];
  for (const tool of tools) {
    const key = tool.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    uniqueTools.push(tool);
  }

  return {
    sessionId: String(raw.sessionId ?? ""),
    answer: String(raw.answer ?? ""),
    citations: normalizeCitations(raw.citations),
    followUpQuestions: normalizeFollowUps(raw.followUpQuestions),
    toolsUsed: uniqueTools,
    timestamp: String(raw.timestamp ?? new Date().toISOString()),
    escalated: Boolean(raw.escalated),
  };
}

function normalizeAuditEntry(raw: unknown, sessionId?: string): AuditEntry {
  const src = (raw ?? {}) as Record<string, unknown>;
  return {
    sessionId,
    role: String(src.role ?? ""),
    content: String(src.content ?? ""),
    timestamp: String(src.timestamp ?? new Date().toISOString()),
  };
}

function normalizeKbDocument(raw: unknown): KbDocument {
  const root = (raw ?? {}) as Record<string, unknown>;
  const src =
    (root.data as Record<string, unknown>) ??
    (root.result as Record<string, unknown>) ??
    (root.payload as Record<string, unknown>) ??
    root;
  const metadata = (src.metadata ?? root.metadata ?? {}) as Record<
    string,
    unknown
  >;

  const documentId = String(src.documentId ?? src.id ?? root.documentId ?? "");
  const fileName = String(
    src.fileName ??
      src.sourceFile ??
      src.file ??
      metadata.source_file ??
      metadata.source ??
      metadata.fileName ??
      "Unknown file",
  );
  const docType = String(
    src.docType ?? metadata.doc_type ?? metadata.docType ?? "unknown",
  );
  const audience = String(src.audience ?? metadata.audience ?? "all");
  const version = String(src.version ?? metadata.version ?? "v1.0");
  const chunksCreated = Number(
    src.chunksCreated ??
      src.chunks ??
      src.chunkCount ??
      src.totalChunks ??
      src.chunks_created ??
      metadata.chunksCreated ??
      metadata.chunkCount ??
      0,
  );
  const ingestedAt = String(
    src.ingestedAt ??
      src.ingestionTime ??
      src.timestamp ??
      metadata.ingested_at ??
      metadata.ingestedAt ??
      src.createdAt ??
      new Date().toISOString(),
  );
  const status = String(src.status ?? "ACTIVE");

  return {
    documentId,
    fileName,
    docType,
    audience,
    version,
    chunksCreated: Number.isFinite(chunksCreated) ? chunksCreated : 0,
    ingestedAt,
    status,
  };
}

function normalizeManagedBooking(raw: unknown): ManagedBooking {
  const src = (raw ?? {}) as Record<string, unknown>;
  const fare = src.fare == null ? null : Number(src.fare);
  return {
    pnr: String(src.pnr ?? ""),
    userId: src.userId == null ? null : String(src.userId),
    username: src.username == null ? null : String(src.username),
    flightNo: String(src.flightNo ?? ""),
    flightDate: String(src.flightDate ?? ""),
    seatNo: src.seatNo == null ? null : String(src.seatNo),
    fare: Number.isFinite(fare) ? fare : null,
    status: String(src.status ?? ""),
    bookedAt: src.bookedAt == null ? null : String(src.bookedAt),
    updatedAt: src.updatedAt == null ? null : String(src.updatedAt),
  };
}

function normalizeFlight(raw: unknown): FlightRecord {
  const src = (raw ?? {}) as Record<string, unknown>;
  const id = (src.id ?? {}) as Record<string, unknown>;
  return {
    flightNo: String(src.flightNo ?? id.flightNo ?? ""),
    flightDate: String(src.flightDate ?? id.flightDate ?? ""),
    origin: String(src.origin ?? ""),
    destination: String(src.destination ?? ""),
    departure: String(src.departure ?? ""),
    arrival: String(src.arrival ?? ""),
    status: String(src.status ?? "SCHEDULED"),
  };
}

function normalizeFlightSeat(raw: unknown): FlightSeat {
  const src = (raw ?? {}) as Record<string, unknown>;
  const id = (src.id ?? {}) as Record<string, unknown>;
  const fare = Number(src.fare ?? 0);
  return {
    flightNo: String(id.flightNo ?? ""),
    seatNo: String(id.seatNo ?? ""),
    seatClass: String(src.seatClass ?? "ECO") as FlightSeat["seatClass"],
    fare: Number.isFinite(fare) ? fare : 0,
    occupancyStatus: String(src.occupancyStatus ?? "EMPTY") as FlightSeat["occupancyStatus"],
  };
}

export const api = {
  login: (body: LoginRequest) =>
    apiClient
      .post<AuthResponse>(ENDPOINTS.auth.login, body)
      .then((r) => r.data),

  register: (body: RegisterRequest) =>
    apiClient
      .post<AuthResponse>(ENDPOINTS.auth.register, body)
      .then((r) => r.data),

  health: () =>
    apiClient.get<HealthStatus>(ENDPOINTS.health).then((r) => r.data),

  chat: (body: ChatRequest) =>
    apiClient
      .post<Record<string, unknown>>(ENDPOINTS.chat, body)
      .then((r) => normalizeChat(r.data)),

  bookings: () =>
    apiClient.get<Booking[]>(ENDPOINTS.bookingsMy).then((r) => r.data),

  managedBookings: () =>
    apiClient
      .get<unknown[]>(ENDPOINTS.bookingsManage)
      .then((r) =>
        (Array.isArray(r.data) ? r.data : []).map((entry) =>
          normalizeManagedBooking(entry),
        ),
      ),

  updateBookingStatus: (body: UpdateBookingStatusRequest) =>
    apiClient
      .patch<unknown>(ENDPOINTS.bookingStatus(body.pnr), {
        status: body.status,
      })
      .then((r) => normalizeManagedBooking(r.data)),

  flights: () =>
    apiClient
      .get<unknown[]>(ENDPOINTS.flights)
      .then((r) =>
        (Array.isArray(r.data) ? r.data : []).map((entry) =>
          normalizeFlight(entry),
        ),
      ),

  createFlight: (body: FlightCreateRequest) =>
    apiClient
      .post<unknown>(ENDPOINTS.flights, body)
      .then((r) => normalizeFlight(r.data)),

  deleteFlight: (flightNo: string, flightDate: string) =>
    apiClient
      .delete(ENDPOINTS.flightDelete(flightNo, flightDate))
      .then(() => undefined),

  updateFlightStatus: (body: UpdateFlightStatusRequest) =>
    apiClient
      .patch<unknown>(ENDPOINTS.flightStatus(body.flightNo, body.flightDate), {
        status: body.status,
      })
      .then((r) => normalizeFlight(r.data)),

  flightSeats: (flightNo: string) =>
    apiClient
      .get<unknown[]>(ENDPOINTS.flightSeats(flightNo))
      .then((r) =>
        (Array.isArray(r.data) ? r.data : []).map((entry) =>
          normalizeFlightSeat(entry),
        ),
      ),

  addFlightSeat: (body: AddFlightSeatRequest) =>
    apiClient
      .post<unknown>(ENDPOINTS.flightSeats(body.flightNo), {
        seatNo: body.seatNo,
        seatClass: body.seatClass,
        fare: body.fare,
      })
      .then((r) => normalizeFlightSeat(r.data)),

  removeFlightSeat: (body: RemoveFlightSeatRequest) =>
    apiClient
      .delete(ENDPOINTS.flightSeat(body.flightNo, body.seatNo))
      .then(() => undefined),

  auditAll: () =>
    apiClient.get<Record<string, unknown>>(ENDPOINTS.audits).then((r) => {
      const payload = r.data;
      if (Array.isArray(payload)) {
        return payload.map((entry) => normalizeAuditEntry(entry));
      }

      const flattened: AuditEntry[] = [];
      Object.entries(payload ?? {}).forEach(([sessionId, messages]) => {
        if (!Array.isArray(messages)) return;
        messages.forEach((entry) => {
          flattened.push(normalizeAuditEntry(entry, sessionId));
        });
      });

      return flattened.sort(
        (a, b) => Date.parse(b.timestamp) - Date.parse(a.timestamp),
      );
    }),

  audit: (sessionId: string) =>
    apiClient
      .get<unknown[]>(ENDPOINTS.audit(sessionId))
      .then((r) =>
        (Array.isArray(r.data) ? r.data : []).map((entry) =>
          normalizeAuditEntry(entry, sessionId),
        ),
      ),

  deleteAudit: (sessionId: string) =>
    apiClient.delete(ENDPOINTS.audit(sessionId)).then(() => undefined),

  escalations: (filters: EscalationFilters) =>
    apiClient
      .get<Escalation[]>(ENDPOINTS.escalations, {
        params: {
          status: filters.status || undefined,
          issueType: filters.issueType || undefined,
          passengerUserId: filters.passengerUserId || undefined,
          pnr: filters.pnr || undefined,
        },
      })
      .then((r) => r.data),

  updateEscalationStatus: (body: UpdateEscalationStatusRequest) =>
    apiClient
      .patch<Escalation>(ENDPOINTS.escalationStatus(body.escalationId), {
        status: body.status,
      })
      .then((r) => r.data),

  kbDocuments: () =>
    apiClient
      .get<unknown[]>(ENDPOINTS.kbDocuments)
      .then((r) =>
        (Array.isArray(r.data) ? r.data : []).map((d) =>
          normalizeKbDocument(d),
        ),
      ),

  kbIngest: (body: KbIngestRequest) => {
    const form = new FormData();
    form.append("file", body.file);
    form.append("docType", body.docType);
    form.append("audience", body.audience);
    form.append("version", body.version);
    return apiClient
      .post<unknown>(ENDPOINTS.kbIngest, form, {
        headers: { "Content-Type": "multipart/form-data" },
      })
      .then((r) => normalizeKbDocument(r.data));
  },

  deleteKbDocument: (id: string) =>
    apiClient.delete(ENDPOINTS.kbDocument(id)).then(() => undefined),

  adminUsers: () =>
    apiClient.get<UserSummary[]>(ENDPOINTS.adminUsers).then((r) => r.data),

  conversationMetrics: () =>
    apiClient
      .get<ConversationMetric[]>(ENDPOINTS.adminMetrics)
      .then((r) => r.data),

  getDemoCredentials: () => {
    const enableDemo = useUiStore.getState().enableDemoCredentials;
    if (!enableDemo) return [];
    return DEMO_CREDENTIALS;
  },
};

// ─── SSE streaming types ──────────────────────────────────────────────────────

export type StreamEvent =
  | { type: "token"; data: string }
  | { type: "done"; data: ChatResponse }
  | { type: "error"; data: string };

/**
 * POST /api/chat/async — consumes the Spring SseEmitter stream.
 *
 * The server emits three SSE event names:
 *   • token  → plain text word/token (one at a time, split on whitespace)
 *   • done   → full ChatResponse JSON (signals completion)
 *   • error  → error string
 *
 * Because EventSource only supports GET, we use fetch + ReadableStream and
 * parse the SSE wire format (`event:\ndata:\n\n`) manually.
 */
export async function* chatStream(
  body: ChatRequest,
): AsyncGenerator<StreamEvent> {
  const token = getAuthToken();
  const response = await fetch(`${API_BASE_URL}${ENDPOINTS.chatAsync}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "text/event-stream",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(body),
  });

  if (!response.ok) {
    yield {
      type: "error",
      data: `HTTP ${response.status}: ${response.statusText}`,
    };
    return;
  }
  if (!response.body) {
    yield {
      type: "error",
      data: "No response body — streaming not supported.",
    };
    return;
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      buffer += decoder.decode(value, { stream: true });

      // SSE events are separated by blank lines (\n\n).
      // We accumulate lines until we hit a blank line, then dispatch the event.
      const parts = buffer.split("\n\n");
      // Keep the last (potentially incomplete) part in buffer
      buffer = parts.pop() ?? "";

      for (const part of parts) {
        let eventName = "";
        let eventData = "";
        for (const line of part.split("\n")) {
          if (line.startsWith("event:")) eventName = line.slice(6).trim();
          else if (line.startsWith("data:")) eventData = line.slice(5).trim();
        }
        if (!eventName || !eventData) continue;

        if (eventName === "token") {
          yield { type: "token", data: eventData };
        } else if (eventName === "done") {
          try {
            yield { type: "done", data: normalizeChat(JSON.parse(eventData)) };
          } catch {
            yield {
              type: "error",
              data: "Failed to parse completion payload.",
            };
          }
        } else if (eventName === "error") {
          yield { type: "error", data: eventData };
        }
      }
    }
  } finally {
    reader.releaseLock();
  }
}

/** Seed accounts created by the Postman regression collection — handy for quick sign-in. */
const DEMO_CREDENTIALS: {
  label: string;
  username: string;
  password: string;
  role: Role;
}[] = [
  {
    label: "Passenger",
    username: "passenger1",
    password: "Pass@123",
    role: "PASSENGER",
  },
  {
    label: "Airline Staff",
    username: "staff1",
    password: "Staff@123",
    role: "AIRLINE_STAFF",
  },
  { label: "Admin", username: "admin1", password: "Admin@123", role: "ADMIN" },
];
