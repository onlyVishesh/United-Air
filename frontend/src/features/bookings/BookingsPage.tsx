import {
  Armchair,
  CalendarDays,
  CheckCircle2,
  Clock3,
  Luggage,
  MessageSquareText,
  Plane,
  RotateCw,
  Ticket,
  Wallet,
} from "lucide-react";
import { motion } from "motion/react";
import { useNavigate } from "react-router";
import { EmptyState } from "../../app/components/common/EmptyState";
import { ErrorState } from "../../app/components/common/ErrorState";
import { PageHeader } from "../../app/components/common/PageHeader";
import { StatusPill } from "../../app/components/common/StatusPill";
import { PageContainer } from "../../app/components/layout/PageContainer";
import { Button } from "../../app/components/ui/button";
import { Skeleton } from "../../app/components/ui/skeleton";
import { useBookings } from "../../hooks/queries";
import type { Booking } from "../../types";

type Tone = "success" | "info" | "warning" | "danger" | "neutral";

function statusTone(status: string): Tone {
  const s = status.toUpperCase();
  if (
    s.includes("CONFIRM") ||
    s.includes("HK") ||
    s.includes("TK") ||
    s.includes("TICKET")
  )
    return "success";
  if (s.includes("CHECK")) return "info";
  if (
    s.includes("DELAY") ||
    s.includes("HOLD") ||
    s.includes("PENDING") ||
    s.includes("WAIT")
  )
    return "warning";
  if (s.includes("CANCEL") || s.includes("XX") || s.includes("NO"))
    return "danger";
  return "neutral";
}

function prettyStatus(status: string) {
  return status.replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase());
}

function fmtDate(iso: string) {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleDateString([], {
    weekday: "short",
    month: "short",
    day: "numeric",
    year: "numeric",
  });
}

function fmtFare(fare: number | null) {
  if (fare == null) return "—";
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(fare);
}

function BookingCard({ booking, index }: { booking: Booking; index: number }) {
  const navigate = useNavigate();
  const bookingPrompt = [
    `Help me with this booking: PNR ${booking.pnr}.`,
    `Flight ${booking.flightNo} on ${booking.flightDate}.`,
    `Current status: ${booking.status}.`,
    `Seat: ${booking.seatNo || "not assigned"}.`,
    "Please use this booking context for your answer.",
  ].join(" ");
  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.05 }}
      className="group overflow-hidden rounded-2xl border border-border bg-card panel-glow transition-all hover:-translate-y-0.5 hover:shadow-md"
    >
      <div className="flex items-center justify-between border-b border-border bg-gradient-to-r from-brand-blue/8 via-brand-sky/4 to-transparent px-5 py-3">
        <div className="flex items-center gap-2.5">
          <span className="grid size-8 place-items-center rounded-lg bg-brand-blue text-white">
            <Plane className="size-4 -rotate-45" />
          </span>
          <div>
            <p className="text-sm font-semibold leading-tight">
              {booking.flightNo || "UnitedAir flight"}
            </p>
            <p className="text-[11px] text-muted-foreground">
              Booking reference
            </p>
          </div>
        </div>
        <StatusPill tone={statusTone(booking.status)}>
          {prettyStatus(booking.status)}
        </StatusPill>
      </div>

      <div className="grid gap-4 px-5 py-4 sm:grid-cols-3">
        <div className="flex items-center gap-2.5">
          <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-secondary text-brand-blue">
            <Ticket className="size-4" />
          </span>
          <div className="min-w-0">
            <p className="text-[11px] uppercase tracking-wide text-muted-foreground">
              PNR
            </p>
            <p className="truncate font-mono text-sm font-semibold">
              {booking.pnr}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2.5">
          <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-secondary text-brand-blue">
            <CalendarDays className="size-4" />
          </span>
          <div className="min-w-0">
            <p className="text-[11px] uppercase tracking-wide text-muted-foreground">
              Travel date
            </p>
            <p className="truncate text-sm font-medium">
              {fmtDate(booking.flightDate)}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2.5">
          <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-secondary text-brand-blue">
            <Armchair className="size-4" />
          </span>
          <div className="min-w-0">
            <p className="text-[11px] uppercase tracking-wide text-muted-foreground">
              Seat
            </p>
            <p className="truncate text-sm font-medium">
              {booking.seatNo || "Not assigned"}
            </p>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border px-5 py-3">
        <div className="text-sm">
          <span className="text-xs text-muted-foreground">Fare paid </span>
          <span className="font-display text-lg font-bold">
            {fmtFare(booking.fare)}
          </span>
        </div>
        <Button
          variant="outline"
          size="sm"
          onClick={() => navigate("/app/chat", { state: { bookingPrompt } })}
        >
          <MessageSquareText className="size-4" /> Ask assistant
        </Button>
      </div>
    </motion.div>
  );
}

export function BookingsPage() {
  const { data, isLoading, isError, refetch, isFetching } = useBookings();

  const confirmed =
    data?.filter((b) => statusTone(b.status) === "success").length ?? 0;
  const pending =
    data?.filter(
      (b) =>
        statusTone(b.status) === "warning" || statusTone(b.status) === "info",
    ).length ?? 0;
  const totalFare = data?.reduce((sum, b) => sum + (b.fare ?? 0), 0) ?? 0;

  return (
    <PageContainer>
      <PageHeader
        title="My Bookings"
        description="Your upcoming and past trips with UnitedAir."
        breadcrumbs={[
          { label: "Home", to: "/app/chat" },
          { label: "My Bookings" },
        ]}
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

      <div className="mb-5 grid gap-3 sm:grid-cols-3">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <CheckCircle2 className="size-4 text-success" /> Confirmed trips
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {confirmed}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Clock3 className="size-4 text-warning" /> In progress
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {pending}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Wallet className="size-4 text-brand-blue" /> Total fare value
          </p>
          <p className="font-display text-2xl font-bold">
            {fmtFare(totalFare)}
          </p>
        </div>
      </div>

      {isError ? (
        <ErrorState
          title="Couldn't load your bookings"
          onRetry={() => refetch()}
        />
      ) : isLoading ? (
        <div className="grid gap-4 md:grid-cols-2">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-44 w-full rounded-2xl" />
          ))}
        </div>
      ) : data && data.length > 0 ? (
        <div className="grid gap-4 md:grid-cols-2">
          {data.map((b, i) => (
            <BookingCard key={b.pnr} booking={b} index={i} />
          ))}
        </div>
      ) : (
        <EmptyState
          icon={Luggage}
          title="No bookings yet"
          description="When you book a trip, it will appear here."
        />
      )}
    </PageContainer>
  );
}
