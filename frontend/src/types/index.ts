// Domain types for the UnitedAir assistant platform.
// These mirror the real backend response shapes (see REST API spec + DTOs).

export type Role = "PASSENGER" | "AIRLINE_STAFF" | "ADMIN";

export interface UserSummary {
  userId: string;
  username: string;
  role: Role;
}

export interface ConversationMetric {
  day: string;
  conversations: number;
}

export interface AuthUser {
  userId: string;
  username: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  tokenType?: string;
  userId: string;
  username: string;
  role: Role;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  userId?: string;
  username: string;
  password: string;
  role: Role;
}

/** Matches backend `com.infy.unitedair.model.Citation`. */
export interface Citation {
  pageNumber: number;
  fileName: string;
  excerpt: string;
  score: number;
}

export interface ChatRequest {
  sessionId: string;
  message: string;
}

/** Normalized chat response (followUpQuestions flattened to strings in the API layer). */
export interface ChatResponse {
  sessionId: string;
  answer: string;
  citations: Citation[];
  followUpQuestions: string[];
  toolsUsed: string[];
  timestamp: string;
  escalated: boolean;
}

export interface ChatMessage {
  id: string;
  role: "user" | "assistant";
  content: string;
  timestamp: string;
  citations?: Citation[];
  followUpQuestions?: string[];
  toolsUsed?: string[];
  escalated?: boolean;
  pending?: boolean;
  error?: boolean;
  /** true while SSE tokens are still arriving */
  streaming?: boolean;
}

export interface Conversation {
  id: string;
  title: string;
  sessionId: string;
  createdAt: string;
  updatedAt: string;
  messages: ChatMessage[];
}

export type BookingStatus = string;

/** Matches backend `MyBookingDto`. Status is a free-form string from the DB. */
export interface Booking {
  pnr: string;
  flightNo: string;
  flightDate: string; // ISO date (yyyy-MM-dd)
  seatNo: string | null;
  fare: number | null;
  status: string;
}

export interface ManagedBooking {
  pnr: string;
  userId: string | null;
  username: string | null;
  flightNo: string;
  flightDate: string;
  seatNo: string | null;
  fare: number | null;
  status: string;
  bookedAt: string | null;
  updatedAt: string | null;
}

export interface UpdateBookingStatusRequest {
  pnr: string;
  status: string;
}

export type FlightStatus =
  | "SCHEDULED"
  | "ON_TIME"
  | "DELAYED"
  | "BOARDING"
  | "CHECKIN_IN_PROGRESS"
  | "DEPARTED"
  | "ARRIVED"
  | "LANDED"
  | "DIVERTED"
  | "CANCELLED";

export type SeatClass = "ECO" | "PREM_ECO" | "BUSINESS";

export type SeatOccupancyStatus = "BOOKED" | "EMPTY";

export interface FlightRecord {
  flightNo: string;
  flightDate: string;
  origin: string;
  destination: string;
  departure: string;
  arrival: string;
  status: string;
}

export interface FlightSeat {
  flightNo: string;
  seatNo: string;
  seatClass: SeatClass;
  fare: number;
  occupancyStatus: SeatOccupancyStatus;
}

export interface FlightCreateRequest {
  flightNo: string;
  flightDate: string;
  origin: string;
  destination: string;
  departure: string;
  arrival: string;
  createDefaultSeats: boolean;
}

export interface UpdateFlightStatusRequest {
  flightNo: string;
  flightDate: string;
  status: FlightStatus;
}

export interface AddFlightSeatRequest {
  flightNo: string;
  seatNo: string;
  seatClass: SeatClass;
  fare: number;
}

export interface RemoveFlightSeatRequest {
  flightNo: string;
  seatNo: string;
}

/** Matches backend `EscalationViewDto`. issueType/status/target are free-form strings. */
export interface Escalation {
  escalationId: number;
  passengerUserId: string | null;
  raisedByUserId: string | null;
  pnr: string | null;
  issueType: string | null;
  summary: string | null;
  conversationHistory: string | null;
  target: string | null;
  status: string | null;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface EscalationFilters {
  status?: string;
  issueType?: string;
  passengerUserId?: string;
  pnr?: string;
}

/** A single turn in an audit / session history — matches backend `ChatMessageDto`. */
export interface AuditEntry {
  sessionId?: string;
  role: string; // "user" | "assistant"
  content: string;
  timestamp: string;
}

export interface UpdateEscalationStatusRequest {
  escalationId: number;
  status: string;
}

/** Matches backend `KBDocumentInfo`. */
export interface KbDocument {
  documentId: string;
  fileName: string;
  docType: string;
  audience: string;
  version: string;
  chunksCreated: number;
  ingestedAt: string;
  status: string;
}

export interface KbIngestRequest {
  file: File;
  docType: string;
  audience: string;
  version: string;
}

/** Matches backend `GET /api/health` — { status, vectorStore, timestamp }. */
export interface HealthStatus {
  status: "UP" | "DEGRADED" | "DOWN";
  vectorStore: string; // "CONNECTED" | "DOWN"
  timestamp: string;
  llm?: string;
}
