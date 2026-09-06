import {
  ClipboardCheck,
  RefreshCw,
  Search,
  ShieldCheck,
  Ticket,
  UserRound,
} from "lucide-react";
import { useMemo, useState } from "react";
import { DataTable, type Column } from "../../app/components/common/DataTable";
import { EmptyState } from "../../app/components/common/EmptyState";
import { ErrorState } from "../../app/components/common/ErrorState";
import { PageHeader } from "../../app/components/common/PageHeader";
import { StatusPill } from "../../app/components/common/StatusPill";
import { PageContainer } from "../../app/components/layout/PageContainer";
import { Button } from "../../app/components/ui/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "../../app/components/ui/select";
import { Skeleton } from "../../app/components/ui/skeleton";
import {
  useManagedBookings,
  useUpdateBookingStatus,
} from "../../hooks/queries";
import type { ManagedBooking } from "../../types";

const STATUS_OPTIONS = [
  { value: "CONFIRMED", label: "Confirmed" },
  { value: "CHECKED_IN", label: "Checked In" },
  { value: "REFUND_REQUESTED", label: "Refund Requested" },
  { value: "REFUND_INITIATED", label: "Refund Initiated" },
  { value: "REFUNDED", label: "Refunded" },
] as const;

function displayStatus(status: string): string {
  const normalized = status.toUpperCase();
  if (normalized === "REFUND_REQUESTED") return "Refund Requested";
  if (normalized === "REFUND_INITIATED") return "Refund Initiated";
  if (normalized === "REFUNDED") return "Refunded";
  return status.replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase());
}

function statusTone(
  status: string,
): "success" | "warning" | "danger" | "info" | "neutral" {
  const normalized = status.toUpperCase();
  if (normalized === "CONFIRMED") return "success";
  if (normalized === "CHECKED_IN") return "success";
  if (normalized === "REFUND_REQUESTED") return "warning";
  if (normalized === "REFUND_INITIATED") return "warning";
  if (normalized === "REFUNDED") return "info";
  return "neutral";
}

function toApiStatus(uiValue: string): string {
  return uiValue;
}

export function BookingManagementPage() {
  const { data, isLoading, isError, refetch, isFetching } =
    useManagedBookings();
  const updateStatus = useUpdateBookingStatus();
  const [query, setQuery] = useState("");
  const [draftStatuses, setDraftStatuses] = useState<Record<string, string>>(
    {},
  );

  const rows = data ?? [];
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return rows;
    return rows.filter((row) =>
      `${row.pnr} ${row.username ?? ""} ${row.userId ?? ""} ${row.flightNo}`
        .toLowerCase()
        .includes(q),
    );
  }, [rows, query]);

  const isCheckedIn = rows.filter(
    (r) => r.status.toUpperCase() === "CHECKED_IN",
  ).length;
  const refundInitiated = rows.filter((r) => {
    const status = r.status.toUpperCase();
    return status === "REFUND_INITIATED";
  }).length;
  const confirmed = rows.filter(
    (r) => r.status.toUpperCase() === "CONFIRMED",
  ).length;
  const refunded = rows.filter((r) => {
    const status = r.status.toUpperCase();
    return status === "REFUNDED";
  }).length;

  const columns: Column<ManagedBooking>[] = [
    {
      key: "pnr",
      header: "PNR",
      sortable: true,
      accessor: (r) => r.pnr,
      cell: (r) => (
        <span className="font-mono text-xs font-semibold">{r.pnr}</span>
      ),
    },
    {
      key: "user",
      header: "Passenger",
      sortable: true,
      accessor: (r) => r.username ?? "",
      cell: (r) => (
        <div>
          <p className="font-medium">{r.username ?? "Unknown"}</p>
          <p className="font-mono text-xs text-muted-foreground">
            {r.userId ?? "-"}
          </p>
        </div>
      ),
    },
    {
      key: "flight",
      header: "Flight",
      sortable: true,
      accessor: (r) => `${r.flightNo}-${r.flightDate}`,
      cell: (r) => (
        <div>
          <p className="font-medium">{r.flightNo}</p>
          <p className="text-xs text-muted-foreground">{r.flightDate}</p>
        </div>
      ),
      className: "hidden md:table-cell",
    },
    {
      key: "status",
      header: "Current Status",
      sortable: true,
      accessor: (r) => r.status,
      cell: (r) => (
        <StatusPill tone={statusTone(r.status)}>
          {displayStatus(r.status)}
        </StatusPill>
      ),
    },
    {
      key: "action",
      header: "Update",
      accessor: (r) => draftStatuses[r.pnr] ?? r.status,
      cell: (r) => {
        const selected = draftStatuses[r.pnr] ?? r.status;
        const apiStatus = toApiStatus(selected);
        const changed = apiStatus !== r.status;
        const pending = updateStatus.isPending;

        return (
          <div
            className="flex min-w-[240px] items-center gap-2"
            onClick={(e) => e.stopPropagation()}
          >
            <Select
              value={selected}
              onValueChange={(value) =>
                setDraftStatuses((prev) => ({ ...prev, [r.pnr]: value }))
              }
            >
              <SelectTrigger className="h-8">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {STATUS_OPTIONS.map((opt) => (
                  <SelectItem key={opt.value} value={opt.value}>
                    {opt.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Button
              size="sm"
              variant="outline"
              disabled={!changed || pending}
              onClick={() => {
                updateStatus.mutate({ pnr: r.pnr, status: selected });
              }}
            >
              Save
            </Button>
          </div>
        );
      },
      className: "w-[280px]",
    },
  ];

  return (
    <PageContainer>
      <PageHeader
        title="Booking Management"
        description="Staff/Admin controls to review bookings and update status lifecycle."
        breadcrumbs={[{ label: "Operations" }, { label: "Booking Management" }]}
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => refetch()}
            disabled={isFetching}
          >
            <RefreshCw
              className={`size-4 ${isFetching ? "animate-spin" : ""}`}
            />{" "}
            Refresh
          </Button>
        }
      />

      <div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Ticket className="size-4 text-success" /> Confirmed
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {confirmed}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <ClipboardCheck className="size-4 text-success" /> Checked In
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {isCheckedIn}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <ShieldCheck className="size-4 text-brand-sky" /> Refund Initiated
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {refundInitiated}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <ShieldCheck className="size-4 text-brand-sky" /> Refunded
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {refunded}
          </p>
        </div>
      </div>

      <div className="mb-4 relative max-w-sm">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search by PNR, user, flight..."
          className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
        />
      </div>

      {isError ? (
        <ErrorState title="Couldn't load bookings" onRetry={() => refetch()} />
      ) : isLoading ? (
        <Skeleton className="h-96 w-full rounded-xl" />
      ) : (
        <DataTable
          data={filtered}
          columns={columns}
          rowKey={(r) => r.pnr}
          emptyState={
            <EmptyState
              icon={UserRound}
              title="No bookings found"
              description="Try changing filters or ensure booking data is available."
            />
          }
        />
      )}
    </PageContainer>
  );
}
