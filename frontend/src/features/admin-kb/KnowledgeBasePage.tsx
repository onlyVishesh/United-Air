import { zodResolver } from "@hookform/resolvers/zod";
import {
  CheckCircle2,
  Database,
  Files,
  FileText,
  Layers,
  Loader2,
  Trash2,
  UploadCloud,
} from "lucide-react";
import { motion } from "motion/react";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";
import { ConfirmModal } from "../../app/components/common/ConfirmModal";
import { DataTable, type Column } from "../../app/components/common/DataTable";
import { EmptyState } from "../../app/components/common/EmptyState";
import { ErrorState } from "../../app/components/common/ErrorState";
import { FileUploadDropzone } from "../../app/components/common/FileUploadDropzone";
import { PageHeader } from "../../app/components/common/PageHeader";
import { StatusPill } from "../../app/components/common/StatusPill";
import { PageContainer } from "../../app/components/layout/PageContainer";
import { Button } from "../../app/components/ui/button";
import { Label } from "../../app/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "../../app/components/ui/select";
import { Skeleton } from "../../app/components/ui/skeleton";
import {
  useDeleteKbDocument,
  useKbDocuments,
  useKbIngest,
} from "../../hooks/queries";
import type { KbDocument } from "../../types";
import { AUDIENCES, kbIngestSchema, type KbIngestValues } from "./schemas";

function label(v: string) {
  return v
    .replace(/_/g, " ")
    .toLowerCase()
    .replace(/\b\w/g, (c) => c.toUpperCase());
}

function statusTone(
  status: string,
): "success" | "warning" | "danger" | "neutral" {
  const s = (status ?? "").toUpperCase();
  if (s.includes("ACTIVE") || s.includes("INDEX") || s.includes("SUCCESS"))
    return "success";
  if (s.includes("PROCESS") || s.includes("PENDING")) return "warning";
  if (s.includes("FAIL") || s.includes("ERROR")) return "danger";
  return "neutral";
}

interface IngestActivity {
  id: string;
  fileName: string;
  chunks: number;
  at: string;
}

function formatIngestionTime(value: string): string {
  const dt = new Date(value);
  if (Number.isNaN(dt.getTime())) return "Time unavailable";
  return dt.toLocaleTimeString();
}

export function KnowledgeBasePage() {
  const { data, isLoading, isError, refetch } = useKbDocuments();
  const ingest = useKbIngest();
  const deleteDoc = useDeleteKbDocument();

  const [file, setFile] = useState<File | null>(null);
  const [activity, setActivity] = useState<IngestActivity[]>([]);
  const [toDelete, setToDelete] = useState<KbDocument | null>(null);

  const {
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<KbIngestValues>({
    resolver: zodResolver(kbIngestSchema),
    defaultValues: { docType: "", audience: "passenger", version: "v1.0" },
  });

  const onSubmit = (values: KbIngestValues) => {
    if (!file) {
      toast.error("Please choose a file to ingest.");
      return;
    }
    ingest.mutate(
      { file, ...values },
      {
        onSuccess: (doc) => {
          const fallbackId = `tmp-${Date.now()}`;
          const safeChunks = Number.isFinite(doc.chunksCreated)
            ? doc.chunksCreated
            : 0;
          setActivity((a) =>
            [
              {
                id: doc.documentId || fallbackId,
                fileName:
                  doc.fileName && doc.fileName !== "Unknown file"
                    ? doc.fileName
                    : file.name,
                chunks: safeChunks,
                at: doc.ingestedAt || new Date().toISOString(),
              },
              ...a,
            ].slice(0, 5),
          );
          setFile(null);
          reset();
        },
      },
    );
  };

  const totalChunks = data?.reduce((sum, d) => sum + d.chunksCreated, 0) ?? 0;

  const columns: Column<KbDocument>[] = [
    {
      key: "fileName",
      header: "Document",
      sortable: true,
      accessor: (r) => r.fileName,
      cell: (r) => (
        <div className="flex items-center gap-2.5">
          <span className="grid size-8 shrink-0 place-items-center rounded-lg bg-brand-sky/12 text-brand-sky">
            <FileText className="size-4" />
          </span>
          <div className="min-w-0">
            <p className="truncate font-medium">{r.fileName}</p>
            <p className="text-xs text-muted-foreground">
              {r.version} · {r.documentId}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: "docType",
      header: "Type",
      sortable: true,
      accessor: (r) => r.docType,
      cell: (r) => <span className="text-sm">{label(r.docType)}</span>,
      className: "hidden md:table-cell",
    },
    {
      key: "audience",
      header: "Audience",
      sortable: true,
      accessor: (r) => r.audience,
      cell: (r) => <span className="text-sm">{label(r.audience)}</span>,
      className: "hidden lg:table-cell",
    },
    {
      key: "chunks",
      header: "Chunks",
      sortable: true,
      accessor: (r) => r.chunksCreated,
      cell: (r) => (
        <span className="tabular-nums text-sm">{r.chunksCreated}</span>
      ),
      className: "hidden lg:table-cell",
    },
    {
      key: "status",
      header: "Status",
      sortable: true,
      accessor: (r) => r.status,
      cell: (r) => (
        <StatusPill tone={statusTone(r.status)}>{label(r.status)}</StatusPill>
      ),
    },
    {
      key: "actions",
      header: "",
      accessor: () => "",
      cell: (r) => (
        <Button
          variant="ghost"
          size="icon"
          className="text-muted-foreground hover:text-destructive"
          onClick={(e) => {
            e.stopPropagation();
            setToDelete(r);
          }}
          aria-label={`Delete ${r.fileName}`}
        >
          <Trash2 className="size-4" />
        </Button>
      ),
      className: "w-12",
    },
  ];

  const stats = [
    { label: "Documents", value: data?.length ?? 0, icon: Files },
    { label: "Indexed chunks", value: totalChunks, icon: Layers },
    {
      label: "Processing",
      value:
        data?.filter((d) => (d.status ?? "").toUpperCase().includes("PROCESS"))
          .length ?? 0,
      icon: Loader2,
    },
  ];

  return (
    <PageContainer>
      <PageHeader
        title="Knowledge Base"
        description="Govern the documents that power the assistant's retrieval. Ingest, review and remove sources."
        breadcrumbs={[{ label: "Administration" }, { label: "Knowledge Base" }]}
      />

      <div className="mb-6 grid gap-3 sm:grid-cols-3">
        {stats.map((s) => {
          const Icon = s.icon;
          return (
            <div
              key={s.label}
              className="panel-glow flex items-center gap-3 rounded-xl border border-border bg-card p-4"
            >
              <span className="grid size-10 place-items-center rounded-lg bg-secondary text-brand-blue">
                <Icon className="size-5" />
              </span>
              <div>
                <p className="font-display text-2xl font-bold tabular-nums">
                  {s.value}
                </p>
                <p className="text-xs text-muted-foreground">{s.label}</p>
              </div>
            </div>
          );
        })}
      </div>

      <div className="grid gap-6 lg:grid-cols-[380px_1fr]">
        {/* Ingest form */}
        <div className="space-y-4">
          <form
            onSubmit={handleSubmit(onSubmit)}
            className="panel-glow space-y-4 rounded-2xl border border-border bg-card p-5"
          >
            <div className="flex items-center gap-2">
              <UploadCloud className="size-5 text-brand-blue" />
              <h3 className="font-display">Ingest document</h3>
            </div>

            <FileUploadDropzone file={file} onFileSelect={setFile} />

            <div className="space-y-1.5">
              <Label>Document type</Label>
              <Controller
                control={control}
                name="docType"
                render={({ field }) => (
                  <input
                    {...field}
                    placeholder="e.g. baggage_policy"
                    className="h-10 w-full rounded-lg border border-input bg-input-background px-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
                  />
                )}
              />
              {errors.docType && (
                <p className="text-xs text-destructive">
                  {errors.docType.message}
                </p>
              )}
            </div>

            <div className="space-y-1.5">
              <Label>Audience</Label>
              <Controller
                control={control}
                name="audience"
                render={({ field }) => (
                  <Select value={field.value} onValueChange={field.onChange}>
                    <SelectTrigger>
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {AUDIENCES.map((v) => (
                        <SelectItem key={v} value={v}>
                          {label(v)}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                )}
              />
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="version">Version</Label>
              <Controller
                control={control}
                name="version"
                render={({ field }) => (
                  <input
                    id="version"
                    {...field}
                    className="h-10 w-full rounded-lg border border-input bg-input-background px-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
                  />
                )}
              />
              {errors.version && (
                <p className="text-xs text-destructive">
                  {errors.version.message}
                </p>
              )}
            </div>

            <Button
              type="submit"
              className="w-full"
              disabled={ingest.isPending}
            >
              {ingest.isPending ? (
                <Loader2 className="size-4 animate-spin" />
              ) : (
                <UploadCloud className="size-4" />
              )}
              {ingest.isPending ? "Ingesting…" : "Ingest & index"}
            </Button>
          </form>

          {/* Activity timeline */}
          {activity.length > 0 && (
            <div className="panel-glow rounded-2xl border border-border bg-card p-5">
              <h3 className="mb-3 font-display">Recent ingestions</h3>
              <ol className="space-y-3">
                {activity.map((a) => (
                  <motion.li
                    key={a.id}
                    initial={{ opacity: 0, x: -8 }}
                    animate={{ opacity: 1, x: 0 }}
                    className="flex items-start gap-3"
                  >
                    <span className="mt-0.5 grid size-8 shrink-0 place-items-center rounded-lg bg-success/12 text-success">
                      <CheckCircle2 className="size-4" />
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium">
                        {a.fileName}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {a.chunks} chunks · {formatIngestionTime(a.at)}
                      </p>
                    </div>
                  </motion.li>
                ))}
              </ol>
            </div>
          )}
        </div>

        {/* Inventory */}
        <div>
          <h3 className="mb-3 font-display">Document inventory</h3>
          {isError ? (
            <ErrorState
              title="Couldn't load documents"
              onRetry={() => refetch()}
            />
          ) : isLoading ? (
            <Skeleton className="h-96 w-full rounded-xl" />
          ) : (
            <DataTable
              data={data ?? []}
              columns={columns}
              rowKey={(r) => r.documentId}
              emptyState={
                <EmptyState
                  icon={Database}
                  title="Knowledge base is empty"
                  description="Ingest your first document to power the assistant."
                />
              }
            />
          )}
        </div>
      </div>

      <ConfirmModal
        open={!!toDelete}
        onOpenChange={(o) => !o && setToDelete(null)}
        title="Remove document?"
        description={
          <>
            “{toDelete?.fileName}” and its {toDelete?.chunksCreated} indexed
            chunks will be permanently removed from the knowledge base.
          </>
        }
        confirmLabel="Delete document"
        destructive
        loading={deleteDoc.isPending}
        onConfirm={() => {
          if (!toDelete) return;
          deleteDoc.mutate(toDelete.documentId, {
            onSuccess: () => setToDelete(null),
          });
        }}
      />
    </PageContainer>
  );
}
