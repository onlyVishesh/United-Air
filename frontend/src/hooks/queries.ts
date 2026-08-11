import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { api } from "../services/api";
import { extractErrorMessage } from "../services/apiClient";
import type {
  AddFlightSeatRequest,
  EscalationFilters,
  FlightCreateRequest,
  KbIngestRequest,
  RemoveFlightSeatRequest,
  UpdateFlightStatusRequest,
} from "../types";

export const queryKeys = {
  health: ["health"] as const,
  bookings: ["bookings"] as const,
  managedBookings: ["bookings", "manage"] as const,
  flights: ["flights"] as const,
  flightSeats: (flightNo: string) => ["flights", flightNo, "seats"] as const,
  auditAll: ["audit", "all"] as const,
  audit: (sessionId: string) => ["audit", sessionId] as const,
  escalations: (filters: EscalationFilters) =>
    ["escalations", filters] as const,
  kbDocuments: ["kb", "documents"] as const,
  adminUsers: ["admin", "users"] as const,
  conversationMetrics: ["admin", "metrics", "conversations"] as const,
};

export function useHealth() {
  return useQuery({
    queryKey: queryKeys.health,
    queryFn: api.health,
    refetchInterval: 30_000,
  });
}

export function useBookings() {
  return useQuery({ queryKey: queryKeys.bookings, queryFn: api.bookings });
}

export function useManagedBookings() {
  return useQuery({
    queryKey: queryKeys.managedBookings,
    queryFn: api.managedBookings,
  });
}

export function useUpdateBookingStatus() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: api.updateBookingStatus,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.managedBookings });
      qc.invalidateQueries({ queryKey: queryKeys.bookings });
      toast.success("Booking status updated");
    },
    onError: (e) =>
      toast.error(extractErrorMessage(e, "Could not update booking status")),
  });
}

export function useFlights() {
  return useQuery({ queryKey: queryKeys.flights, queryFn: api.flights });
}

export function useFlightSeats(flightNo: string, enabled: boolean) {
  return useQuery({
    queryKey: queryKeys.flightSeats(flightNo),
    queryFn: () => api.flightSeats(flightNo),
    enabled: enabled && flightNo.length > 0,
  });
}

export function useCreateFlight() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: FlightCreateRequest) => api.createFlight(body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.flights });
      toast.success("Flight created");
    },
    onError: (e) => toast.error(extractErrorMessage(e, "Could not create flight")),
  });
}

export function useDeleteFlight() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ flightNo, flightDate }: { flightNo: string; flightDate: string }) =>
      api.deleteFlight(flightNo, flightDate),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.flights });
      toast.success("Flight removed");
    },
    onError: (e) => toast.error(extractErrorMessage(e, "Could not remove flight")),
  });
}

export function useUpdateFlightStatus() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: UpdateFlightStatusRequest) => api.updateFlightStatus(body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.flights });
      toast.success("Flight status updated");
    },
    onError: (e) =>
      toast.error(extractErrorMessage(e, "Could not update flight status")),
  });
}

export function useAddFlightSeat() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: AddFlightSeatRequest) => api.addFlightSeat(body),
    onSuccess: (_data, vars) => {
      qc.invalidateQueries({ queryKey: queryKeys.flightSeats(vars.flightNo) });
      toast.success("Seat added");
    },
    onError: (e) => toast.error(extractErrorMessage(e, "Could not add seat")),
  });
}

export function useRemoveFlightSeat() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: RemoveFlightSeatRequest) => api.removeFlightSeat(body),
    onSuccess: (_data, vars) => {
      qc.invalidateQueries({ queryKey: queryKeys.flightSeats(vars.flightNo) });
      toast.success("Seat removed");
    },
    onError: (e) => toast.error(extractErrorMessage(e, "Could not remove seat")),
  });
}

export function useAudit(sessionId: string, enabled: boolean) {
  return useQuery({
    queryKey: queryKeys.audit(sessionId),
    queryFn: () => api.audit(sessionId),
    enabled: enabled && sessionId.length > 0,
  });
}

export function useAuditAll() {
  return useQuery({
    queryKey: queryKeys.auditAll,
    queryFn: api.auditAll,
  });
}

export function useDeleteAudit() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (sessionId: string) => api.deleteAudit(sessionId),
    onSuccess: (_d, sessionId) => {
      qc.removeQueries({ queryKey: queryKeys.audit(sessionId) });
      toast.success("Audit session cleared");
    },
    onError: (e) =>
      toast.error(extractErrorMessage(e, "Could not clear audit session")),
  });
}

export function useEscalations(filters: EscalationFilters) {
  return useQuery({
    queryKey: queryKeys.escalations(filters),
    queryFn: () => api.escalations(filters),
  });
}

export function useUpdateEscalationStatus() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: api.updateEscalationStatus,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["escalations"] });
      toast.success("Escalation status updated");
    },
    onError: (e) =>
      toast.error(extractErrorMessage(e, "Could not update escalation status")),
  });
}

export function useKbDocuments() {
  return useQuery({
    queryKey: queryKeys.kbDocuments,
    queryFn: api.kbDocuments,
  });
}

export function useKbIngest() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: KbIngestRequest) => api.kbIngest(body),
    onSuccess: (doc, vars) => {
      qc.invalidateQueries({ queryKey: queryKeys.kbDocuments });
      const safeName =
        doc.fileName && doc.fileName !== "Unknown file"
          ? doc.fileName
          : vars.file.name;
      const safeChunks = Number.isFinite(doc.chunksCreated)
        ? doc.chunksCreated
        : 0;
      toast.success(`Ingested "${safeName}" — ${safeChunks} chunks indexed`);
    },
    onError: (e) => toast.error(extractErrorMessage(e, "Ingestion failed")),
  });
}

export function useDeleteKbDocument() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.deleteKbDocument(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.kbDocuments });
      toast.success("Document removed from knowledge base");
    },
    onError: (e) =>
      toast.error(extractErrorMessage(e, "Could not delete document")),
  });
}

export function useAdminUsers() {
  return useQuery({ queryKey: queryKeys.adminUsers, queryFn: api.adminUsers });
}

export function useConversationMetrics() {
  return useQuery({
    queryKey: queryKeys.conversationMetrics,
    queryFn: api.conversationMetrics,
  });
}
