import {
  Bot,
  MessageSquareText,
  ScrollText,
  Search,
  ShieldCheck,
  Trash2,
  User2,
} from "lucide-react";
import { useState } from "react";
import { ConfirmModal } from "../../app/components/common/ConfirmModal";
import { EmptyState } from "../../app/components/common/EmptyState";
import { ErrorState } from "../../app/components/common/ErrorState";
import { PageHeader } from "../../app/components/common/PageHeader";
import { PageContainer } from "../../app/components/layout/PageContainer";
import { Button } from "../../app/components/ui/button";
import { Skeleton } from "../../app/components/ui/skeleton";
import { useAuditAll, useDeleteAudit } from "../../hooks/queries";

export function AuditPage() {
  const [input, setInput] = useState("");
  const [sessionIdFilter, setSessionIdFilter] = useState("");
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [sessionToDelete, setSessionToDelete] = useState("");
  const { data, isLoading, isError, refetch } = useAuditAll();
  const deleteAudit = useDeleteAudit();

  const search = () => setSessionIdFilter(input.trim());
  const filteredData = (data ?? []).filter((entry) => {
    if (!sessionIdFilter) return true;
    return (entry.sessionId ?? "")
      .toLowerCase()
      .includes(sessionIdFilter.toLowerCase());
  });

  const userTurns = filteredData.filter(
    (entry) => entry.role?.toLowerCase() === "user",
  ).length;
  const assistantTurns = filteredData.filter(
    (entry) => entry.role?.toLowerCase() !== "user",
  ).length;

  return (
    <PageContainer>
      <PageHeader
        title="Audit Trail"
        description="Retrieve the full interaction history for any assistant session."
        breadcrumbs={[{ label: "Operations" }, { label: "Audit Trail" }]}
      />

      <div className="mb-5 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <MessageSquareText className="size-4 text-brand-sky" /> Passenger
            turns
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {userTurns}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Bot className="size-4 text-brand-gold" /> Assistant turns
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {assistantTurns}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <ShieldCheck className="size-4 text-success" /> Traceability
          </p>
          <p className="text-sm font-medium">Session-linked audit history</p>
        </div>
      </div>

      <div className="mb-6 flex flex-col gap-2 rounded-xl border border-border bg-card p-4 panel-glow sm:flex-row">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && search()}
            placeholder="Filter by session ID (optional)"
            className="h-10 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 font-mono text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
          />
        </div>
        <Button onClick={search}>
          <Search className="size-4" /> Apply filter
        </Button>
      </div>

      {isError ? (
        <ErrorState
          title="Couldn't load audit history"
          onRetry={() => refetch()}
        />
      ) : isLoading ? (
        <div className="space-y-3">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-24 w-full rounded-xl" />
          ))}
        </div>
      ) : filteredData.length > 0 ? (
        <>
          <div className="mb-4 flex items-center justify-between">
            <div>
              <p className="text-sm text-muted-foreground">Showing</p>
              <p className="text-sm font-medium">
                {sessionIdFilter
                  ? "Filtered audit entries"
                  : "All audit entries"}
              </p>
            </div>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                if (!sessionIdFilter) return;
                setSessionToDelete(sessionIdFilter);
                setConfirmDelete(true);
              }}
              disabled={!sessionIdFilter}
              className="text-destructive hover:text-destructive"
            >
              <Trash2 className="size-4" /> Delete session log
            </Button>
          </div>

          <ol className="relative space-y-4 border-l border-border pl-6">
            {filteredData.map((entry, i) => {
              const isUser = entry.role?.toLowerCase() === "user";
              return (
                <li key={i} className="relative">
                  <span
                    className={`absolute -left-[27px] top-1.5 size-3 rounded-full ring-4 ring-background ${isUser ? "bg-brand-sky" : "bg-brand-gold"}`}
                  />
                  <div className="rounded-xl border border-border bg-card p-4 shadow-sm">
                    <div className="mb-2 flex flex-wrap items-center gap-2">
                      <span className="inline-flex items-center gap-1.5 text-sm font-medium">
                        {isUser ? (
                          <User2 className="size-3.5 text-brand-sky" />
                        ) : (
                          <Bot className="size-3.5 text-brand-gold" />
                        )}
                        {isUser ? "Passenger" : "Assistant"}
                      </span>
                      {entry.sessionId && (
                        <span className="rounded bg-muted px-1.5 py-0.5 font-mono text-[10px] text-muted-foreground">
                          {entry.sessionId}
                        </span>
                      )}
                      <span className="ml-auto text-xs text-muted-foreground">
                        {new Date(entry.timestamp).toLocaleString()}
                      </span>
                    </div>
                    <p className="whitespace-pre-wrap text-sm text-foreground/90">
                      {entry.content}
                    </p>
                  </div>
                </li>
              );
            })}
          </ol>
        </>
      ) : (
        <EmptyState
          icon={ScrollText}
          title="No audit records found"
          description="Try a different session filter or refresh the page."
        />
      )}

      <ConfirmModal
        open={confirmDelete}
        onOpenChange={setConfirmDelete}
        title="Delete this session log?"
        description={
          <>
            All audit records for{" "}
            <span className="font-mono">{sessionToDelete}</span> will be
            permanently removed. This action cannot be undone.
          </>
        }
        confirmLabel="Delete log"
        destructive
        loading={deleteAudit.isPending}
        onConfirm={() =>
          deleteAudit.mutate(sessionToDelete, {
            onSuccess: () => {
              setConfirmDelete(false);
              setSessionToDelete("");
              setInput("");
              setSessionIdFilter("");
            },
          })
        }
      />
    </PageContainer>
  );
}
