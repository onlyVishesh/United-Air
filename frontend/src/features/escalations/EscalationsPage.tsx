import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  LifeBuoy,
  RotateCw,
  Search,
  Tag,
  TimerReset,
  User2,
  X,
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
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
} from "../../app/components/ui/sheet";
import { Skeleton } from "../../app/components/ui/skeleton";
import { useEscalations, useUpdateEscalationStatus } from "../../hooks/queries";
import type { Escalation, EscalationFilters } from "../../types";

const STATUS_OPTIONS = ["ALL", "OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED"];
const ISSUE_OPTIONS = [
  "ALL",
  "PASSENGER_DISPUTE",
  "BAGGAGE",
  "REFUND",
  "FRAUD_RELATED",
  "REGULATORY_COMPLIANCE",
  "AMBIGUOUS_QUERY",
  "OTHER",
];

type Tone = "info" | "warning" | "success" | "neutral" | "danger";

function statusTone(status: string | null): Tone {
  const s = (status ?? "").toUpperCase();
  if (s.includes("OPEN")) return "warning";
  if (s.includes("PROGRESS")) return "info";
  if (s.includes("RESOLVED")) return "success";
  if (s.includes("CLOSED")) return "neutral";
  return "neutral";
}

function label(v: string | null) {
  if (!v) return "—";
  return v
    .replace(/_/g, " ")
    .toLowerCase()
    .replace(/\b\w/g, (c) => c.toUpperCase());
}
function fmt(iso: string | null) {
  if (!iso) return "—";
  const d = new Date(iso);
  return Number.isNaN(d.getTime())
    ? iso
    : d.toLocaleString([], {
        month: "short",
        day: "numeric",
        hour: "2-digit",
        minute: "2-digit",
      });
}

export function EscalationsPage() {
  const [status, setStatus] = useState("ALL");
  const [issueType, setIssueType] = useState("ALL");
  const [pnr, setPnr] = useState("");
  const [passengerUserId, setPassengerUserId] = useState("");
  const [selected, setSelected] = useState<Escalation | null>(null);

  const filters: EscalationFilters = useMemo(
    () => ({
      status: status === "ALL" ? "" : status,
      issueType: issueType === "ALL" ? "" : issueType,
      pnr: pnr.trim(),
      passengerUserId: passengerUserId.trim(),
    }),
    [status, issueType, pnr, passengerUserId],
  );

  const { data, isLoading, isError, refetch, isFetching } =
    useEscalations(filters);
  const updateEscalationStatus = useUpdateEscalationStatus();
  const hasActiveFilters =
    status !== "ALL" || issueType !== "ALL" || pnr || passengerUserId;

  const clearFilters = () => {
    setStatus("ALL");
    setIssueType("ALL");
    setPnr("");
    setPassengerUserId("");
  };

  const openCount =
    data?.filter((e) => (e.status ?? "").toUpperCase().includes("OPEN"))
      .length ?? 0;
  const inProgressCount =
    data?.filter((e) => (e.status ?? "").toUpperCase().includes("PROGRESS"))
      .length ?? 0;
  const resolvedCount =
    data?.filter(
      (e) =>
        (e.status ?? "").toUpperCase().includes("RESOLVED") ||
        (e.status ?? "").toUpperCase().includes("CLOSED"),
    ).length ?? 0;

  const columns: Column<Escalation>[] = [
    {
      key: "escalationId",
      header: "Case",
      sortable: true,
      accessor: (r) => r.escalationId,
      cell: (r) => (
        <span className="font-mono text-xs font-medium">#{r.escalationId}</span>
      ),
    },
    {
      key: "passenger",
      header: "Passenger",
      sortable: true,
      accessor: (r) => r.passengerUserId ?? "",
      cell: (r) => (
        <div>
          <p className="font-medium">{r.passengerUserId ?? "Unknown"}</p>
          <p className="text-xs text-muted-foreground">
            raised by {r.raisedByUserId ?? "—"}
          </p>
        </div>
      ),
    },
    {
      key: "pnr",
      header: "PNR",
      accessor: (r) => r.pnr ?? "",
      cell: (r) => <span className="font-mono text-xs">{r.pnr ?? "—"}</span>,
      className: "hidden md:table-cell",
    },
    {
      key: "issueType",
      header: "Issue",
      sortable: true,
      accessor: (r) => r.issueType ?? "",
      cell: (r) => <span className="text-sm">{label(r.issueType)}</span>,
    },
    {
      key: "target",
      header: "Target",
      accessor: (r) => r.target ?? "",
      cell: (r) => (
        <span className="text-xs text-muted-foreground">{r.target ?? "—"}</span>
      ),
      className: "hidden lg:table-cell",
    },
    {
      key: "status",
      header: "Status",
      sortable: true,
      accessor: (r) => r.status ?? "",
      cell: (r) => (
        <StatusPill tone={statusTone(r.status)}>{label(r.status)}</StatusPill>
      ),
    },
    {
      key: "updatedAt",
      header: "Updated",
      sortable: true,
      accessor: (r) => r.updatedAt ?? "",
      cell: (r) => (
        <span className="text-xs text-muted-foreground">
          {fmt(r.updatedAt)}
        </span>
      ),
      className: "hidden xl:table-cell",
    },
  ];

  return (
    <PageContainer>
      <PageHeader
        title="Escalations"
        description="Review, filter and action passenger escalations routed from the assistant."
        breadcrumbs={[{ label: "Operations" }, { label: "Escalations" }]}
        actions={
          <Button
            variant="outline"
            size="sm"
            onClick={() => refetch()}
            disabled={isFetching}
          >
            <RotateCw
              className={`size-4 ${isFetching ? "animate-spin" : ""}`}
            />{" "}
            Refresh
          </Button>
        }
      />

      <div className="mb-4 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <AlertTriangle className="size-4 text-warning" /> Open
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {openCount}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <TimerReset className="size-4 text-brand-sky" /> In progress
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {inProgressCount}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <CheckCircle2 className="size-4 text-success" /> Resolved / closed
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {resolvedCount}
          </p>
        </div>
      </div>

      {/* Filters */}
      <div className="mb-4 grid gap-3 rounded-xl border border-border bg-card p-4 panel-glow sm:grid-cols-2 lg:grid-cols-4">
        <Select value={status} onValueChange={setStatus}>
          <SelectTrigger>
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {STATUS_OPTIONS.map((o) => (
              <SelectItem key={o} value={o}>
                {o === "ALL" ? "All statuses" : label(o)}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select value={issueType} onValueChange={setIssueType}>
          <SelectTrigger>
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {ISSUE_OPTIONS.map((o) => (
              <SelectItem key={o} value={o}>
                {o === "ALL" ? "All issue types" : label(o)}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <input
            value={pnr}
            onChange={(e) => setPnr(e.target.value)}
            placeholder="Filter by PNR"
            className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
          />
        </div>
        <div className="relative">
          <User2 className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <input
            value={passengerUserId}
            onChange={(e) => setPassengerUserId(e.target.value)}
            placeholder="Passenger ID"
            className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
          />
        </div>
        {hasActiveFilters && (
          <div className="sm:col-span-2 lg:col-span-4">
            <Button
              variant="ghost"
              size="sm"
              onClick={clearFilters}
              className="text-muted-foreground"
            >
              <X className="size-4" /> Clear filters
            </Button>
          </div>
        )}
      </div>

      {isError ? (
        <ErrorState
          title="Couldn't load escalations"
          onRetry={() => refetch()}
        />
      ) : isLoading ? (
        <Skeleton className="h-96 w-full rounded-xl" />
      ) : (
        <DataTable
          data={data ?? []}
          columns={columns}
          rowKey={(r) => String(r.escalationId)}
          onRowClick={setSelected}
          emptyState={
            <EmptyState
              icon={LifeBuoy}
              title="No escalations found"
              description="Try adjusting your filters to see more results."
            />
          }
        />
      )}

      {/* Detail drawer */}
      <Sheet open={!!selected} onOpenChange={(o) => !o && setSelected(null)}>
        <SheetContent className="w-full sm:max-w-md">
          {selected && (
            <>
              <SheetHeader>
                <SheetTitle className="flex items-center gap-2">
                  <span className="font-mono">#{selected.escalationId}</span>
                  <StatusPill tone={statusTone(selected.status)}>
                    {label(selected.status)}
                  </StatusPill>
                </SheetTitle>
              </SheetHeader>
              <div className="space-y-5 px-4 pb-6">
                <div>
                  <p className="text-xs uppercase tracking-wide text-muted-foreground">
                    Summary
                  </p>
                  <p className="mt-1 text-sm">
                    {selected.summary ?? "No summary provided."}
                  </p>
                </div>
                <div className="grid grid-cols-2 gap-4 rounded-xl border border-border bg-muted/30 p-4 text-sm">
                  <div>
                    <p className="text-xs text-muted-foreground">Passenger</p>
                    <p className="font-mono text-xs">
                      {selected.passengerUserId ?? "—"}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-muted-foreground">Raised by</p>
                    <p className="font-mono text-xs">
                      {selected.raisedByUserId ?? "—"}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs text-muted-foreground">PNR</p>
                    <p className="font-mono">{selected.pnr ?? "—"}</p>
                  </div>
                  <div>
                    <p className="text-xs text-muted-foreground">Target</p>
                    <p>{selected.target ?? "—"}</p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Tag className="size-3.5 text-muted-foreground" />
                    <span>{label(selected.issueType)}</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Clock className="size-3.5 text-muted-foreground" />
                    <span className="text-xs">{fmt(selected.createdAt)}</span>
                  </div>
                </div>
                <div>
                  <p className="mb-1.5 text-xs uppercase tracking-wide text-muted-foreground">
                    Update status
                  </p>
                  <div className="flex items-center gap-2">
                    <Select
                      value={(selected.status ?? "OPEN").toUpperCase()}
                      onValueChange={(nextStatus) => {
                        if (
                          !selected ||
                          nextStatus === (selected.status ?? "").toUpperCase()
                        )
                          return;
                        updateEscalationStatus.mutate(
                          {
                            escalationId: selected.escalationId,
                            status: nextStatus,
                          },
                          {
                            onSuccess: (updated) => {
                              setSelected(updated);
                            },
                          },
                        );
                      }}
                    >
                      <SelectTrigger className="w-full">
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {STATUS_OPTIONS.filter((s) => s !== "ALL").map((s) => (
                          <SelectItem key={s} value={s}>
                            {label(s)}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  </div>
                </div>
                {selected.conversationHistory && (
                  <div>
                    <p className="mb-1.5 text-xs uppercase tracking-wide text-muted-foreground">
                      Conversation history
                    </p>
                    <pre className="max-h-64 overflow-auto whitespace-pre-wrap rounded-xl border border-border bg-muted/30 p-3 text-xs leading-relaxed text-foreground/90">
                      {selected.conversationHistory}
                    </pre>
                  </div>
                )}
              </div>
            </>
          )}
        </SheetContent>
      </Sheet>
    </PageContainer>
  );
}
