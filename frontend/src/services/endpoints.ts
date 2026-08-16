// Centralized backend endpoint definitions.
export const ENDPOINTS = {
  auth: {
    register: "/api/auth/register",
    login: "/api/auth/login",
  },
  health: "/api/health",
  chat: "/api/chat",
  chatAsync: "/api/chat/async",
  bookingsMy: "/api/bookings/my",
  bookingsManage: "/api/bookings/manage",
  bookingStatus: (pnr: string) =>
    `/api/bookings/${encodeURIComponent(pnr)}/status`,
  flights: "/api/flights",
  flightDelete: (flightNo: string, flightDate: string) =>
    `/api/flights/${encodeURIComponent(flightNo)}/${encodeURIComponent(flightDate)}`,
  flightStatus: (flightNo: string, flightDate: string) =>
    `/api/flights/${encodeURIComponent(flightNo)}/${encodeURIComponent(flightDate)}/status`,
  flightSeats: (flightNo: string) =>
    `/api/flights/${encodeURIComponent(flightNo)}/seats`,
  flightSeat: (flightNo: string, seatNo: string) =>
    `/api/flights/${encodeURIComponent(flightNo)}/seats/${encodeURIComponent(seatNo)}`,
  audits: "/api/audit",
  audit: (sessionId: string) => `/api/audit/${encodeURIComponent(sessionId)}`,
  escalations: "/api/escalations",
  escalationStatus: (id: number) => `/api/escalations/${id}/status`,
  adminUsers: "/api/admin/users",
  adminMetrics: "/api/admin/metrics/conversations",
  kbIngest: "/api/kb/ingest",
  kbDocuments: "/api/kb/documents",
  kbDocument: (id: string) => `/api/kb/documents/${encodeURIComponent(id)}`,
  apiDocs: "/v3/api-docs",
} as const;
