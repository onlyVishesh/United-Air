import {
  Armchair,
  Plane,
  Plus,
  RefreshCw,
  Search,
  Trash2,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { DataTable, type Column } from "../../app/components/common/DataTable";
import { EmptyState } from "../../app/components/common/EmptyState";
import { ErrorState } from "../../app/components/common/ErrorState";
import { PageHeader } from "../../app/components/common/PageHeader";
import { StatusPill } from "../../app/components/common/StatusPill";
import { PageContainer } from "../../app/components/layout/PageContainer";
import { Button } from "../../app/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "../../app/components/ui/dialog";
import { Input } from "../../app/components/ui/input";
import { Label } from "../../app/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "../../app/components/ui/select";
import { Skeleton } from "../../app/components/ui/skeleton";
import { Switch } from "../../app/components/ui/switch";
import {
  useAddFlightSeat,
  useCreateFlight,
  useDeleteFlight,
  useFlights,
  useFlightSeats,
  useRemoveFlightSeat,
  useUpdateFlightStatus,
} from "../../hooks/queries";
import type {
  FlightRecord,
  FlightSeat,
  FlightStatus,
  SeatClass,
} from "../../types";

const FLIGHT_STATUS_OPTIONS: FlightStatus[] = [
  "SCHEDULED",
  "ON_TIME",
  "DELAYED",
  "BOARDING",
  "CHECKIN_IN_PROGRESS",
  "DEPARTED",
  "ARRIVED",
  "LANDED",
  "DIVERTED",
  "CANCELLED",
];

const SEAT_CLASS_OPTIONS: SeatClass[] = ["BUSINESS", "PREM_ECO", "ECO"];

function titleCaseStatus(status: string): string {
  return status
    .replace(/_/g, " ")
    .toLowerCase()
    .replace(/\b\w/g, (c) => c.toUpperCase());
}

function flightStatusTone(
  status: string,
): "success" | "warning" | "danger" | "info" | "neutral" {
  const value = status.toUpperCase();
  if (
    value === "ON_TIME" ||
    value === "DEPARTED" ||
    value === "ARRIVED" ||
    value === "LANDED"
  ) {
    return "success";
  }
  if (value === "BOARDING" || value === "CHECKIN_IN_PROGRESS") {
    return "info";
  }
  if (value === "DELAYED" || value === "DIVERTED") {
    return "warning";
  }
  if (value === "CANCELLED") {
    return "danger";
  }
  return "neutral";
}

function seatStatusTone(
  status: FlightSeat["occupancyStatus"],
): "success" | "warning" {
  return status === "EMPTY" ? "success" : "warning";
}

function flightKey(flight: Pick<FlightRecord, "flightNo" | "flightDate">): string {
  return `${flight.flightNo}__${flight.flightDate}`;
}

function toDateTimeLocal(value: string): string {
  if (!value) return "";
  return value.length >= 16 ? value.slice(0, 16) : value;
}

export function FlightManagementPage() {
  const { data, isLoading, isError, isFetching, refetch } = useFlights();
  const createFlight = useCreateFlight();
  const deleteFlight = useDeleteFlight();
  const updateStatus = useUpdateFlightStatus();
  const addSeat = useAddFlightSeat();
  const removeSeat = useRemoveFlightSeat();

  const [query, setQuery] = useState("");
  const [selectedFlightKey, setSelectedFlightKey] = useState<string | null>(null);
  const [addFlightOpen, setAddFlightOpen] = useState(false);
  const [manageSeatsOpen, setManageSeatsOpen] = useState(false);
  const [statusDrafts, setStatusDrafts] = useState<Record<string, FlightStatus>>(
    {},
  );
  const [seatQuery, setSeatQuery] = useState("");

  const [createForm, setCreateForm] = useState({
    flightNo: "",
    flightDate: "",
    origin: "",
    destination: "",
    departure: "",
    arrival: "",
    createDefaultSeats: true,
  });

  const [seatForm, setSeatForm] = useState({
    seatNo: "",
    seatClass: "ECO" as SeatClass,
    fare: "0",
  });

  const rows = data ?? [];

  const filteredFlights = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return rows;
    return rows.filter((flight) =>
      `${flight.flightNo} ${flight.flightDate} ${flight.origin} ${flight.destination} ${flight.status}`
        .toLowerCase()
        .includes(q),
    );
  }, [rows, query]);

  useEffect(() => {
    if (!rows.length) {
      setSelectedFlightKey(null);
      return;
    }

    setSelectedFlightKey((current) => {
      if (!current) return flightKey(rows[0]);
      const stillExists = rows.some((f) => flightKey(f) === current);
      return stillExists ? current : flightKey(rows[0]);
    });
  }, [rows]);

  const selectedFlight = useMemo(
    () => rows.find((flight) => flightKey(flight) === selectedFlightKey) ?? null,
    [rows, selectedFlightKey],
  );

  const {
    data: seatData,
    isLoading: isSeatsLoading,
    isError: isSeatsError,
    refetch: refetchSeats,
    isFetching: isSeatsFetching,
  } = useFlightSeats(selectedFlight?.flightNo ?? "", Boolean(selectedFlight));

  const filteredSeats = useMemo(() => {
    const seats = seatData ?? [];
    const q = seatQuery.trim().toLowerCase();
    if (!q) return seats;
    return seats.filter((seat) =>
      `${seat.seatNo} ${seat.seatClass} ${seat.occupancyStatus}`
        .toLowerCase()
        .includes(q),
    );
  }, [seatData, seatQuery]);

  const scheduledCount = rows.filter(
    (f) => f.status.toUpperCase() === "SCHEDULED",
  ).length;
  const activeCount = rows.filter((f) =>
    ["ON_TIME", "BOARDING", "CHECKIN_IN_PROGRESS"].includes(
      f.status.toUpperCase(),
    ),
  ).length;
  const delayedCount = rows.filter((f) =>
    ["DELAYED", "DIVERTED"].includes(f.status.toUpperCase()),
  ).length;
  const cancelledCount = rows.filter(
    (f) => f.status.toUpperCase() === "CANCELLED",
  ).length;

  const submitCreateFlight = () => {
    if (
      !createForm.flightNo.trim() ||
      !createForm.flightDate ||
      !createForm.origin.trim() ||
      !createForm.destination.trim() ||
      !createForm.departure ||
      !createForm.arrival
    ) {
      return;
    }

    createFlight.mutate(
      {
        flightNo: createForm.flightNo.trim().toUpperCase(),
        flightDate: createForm.flightDate,
        origin: createForm.origin.trim().toUpperCase(),
        destination: createForm.destination.trim().toUpperCase(),
        departure: createForm.departure,
        arrival: createForm.arrival,
        createDefaultSeats: createForm.createDefaultSeats,
      },
      {
        onSuccess: () => {
          setCreateForm({
            flightNo: "",
            flightDate: "",
            origin: "",
            destination: "",
            departure: "",
            arrival: "",
            createDefaultSeats: true,
          });
          setAddFlightOpen(false);
        },
      },
    );
  };

  const submitAddSeat = () => {
    if (!selectedFlight) return;
    const fare = Number(seatForm.fare);
    if (!seatForm.seatNo.trim() || !Number.isFinite(fare) || fare < 0) {
      return;
    }

    addSeat.mutate(
      {
        flightNo: selectedFlight.flightNo,
        seatNo: seatForm.seatNo.trim().toUpperCase(),
        seatClass: seatForm.seatClass,
        fare,
      },
      {
        onSuccess: () => {
          setSeatForm({ seatNo: "", seatClass: "ECO", fare: "0" });
        },
      },
    );
  };

  const flightColumns: Column<FlightRecord>[] = [
    {
      key: "flight",
      header: "Flight",
      sortable: true,
      accessor: (row) => `${row.flightNo}-${row.flightDate}`,
      cell: (row) => (
        <div>
          <p className="font-medium">{row.flightNo}</p>
          <p className="text-xs text-muted-foreground">{row.flightDate}</p>
        </div>
      ),
    },
    {
      key: "route",
      header: "Route",
      sortable: true,
      accessor: (row) => `${row.origin}-${row.destination}`,
      cell: (row) => (
        <div>
          <p className="font-medium">
            {row.origin} to {row.destination}
          </p>
          <p className="text-xs text-muted-foreground">
            {toDateTimeLocal(row.departure).replace("T", " ")} to{" "}
            {toDateTimeLocal(row.arrival).replace("T", " ")}
          </p>
        </div>
      ),
      className: "hidden md:table-cell",
    },
    {
      key: "status",
      header: "Current Status",
      sortable: true,
      accessor: (row) => row.status,
      cell: (row) => (
        <StatusPill tone={flightStatusTone(row.status)}>
          {titleCaseStatus(row.status)}
        </StatusPill>
      ),
    },
    {
      key: "status-update",
      header: "Change Status",
      accessor: (row) =>
        statusDrafts[flightKey(row)] ??
        (row.status.toUpperCase() as FlightStatus),
      cell: (row) => {
        const key = flightKey(row);
        const selected =
          statusDrafts[key] ?? (row.status.toUpperCase() as FlightStatus);
        const changed = selected !== row.status.toUpperCase();

        return (
          <div
            className="flex min-w-[260px] items-center gap-2"
            onClick={(e) => e.stopPropagation()}
          >
            <Select
              value={selected}
              onValueChange={(value) =>
                setStatusDrafts((prev) => ({
                  ...prev,
                  [key]: value as FlightStatus,
                }))
              }
            >
              <SelectTrigger className="h-8">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {FLIGHT_STATUS_OPTIONS.map((status) => (
                  <SelectItem key={status} value={status}>
                    {titleCaseStatus(status)}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Button
              size="sm"
              variant="outline"
              disabled={!changed || updateStatus.isPending}
              onClick={() =>
                updateStatus.mutate({
                  flightNo: row.flightNo,
                  flightDate: row.flightDate,
                  status: selected,
                })
              }
            >
              Save
            </Button>
          </div>
        );
      },
      className: "w-[300px]",
    },
    {
      key: "actions",
      header: "Actions",
      accessor: (row) => row.flightNo,
      cell: (row) => (
        <div
          className="flex items-center gap-2"
          onClick={(e) => e.stopPropagation()}
        >
          <Button
            size="sm"
            variant="outline"
            onClick={() => {
              setSelectedFlightKey(flightKey(row));
              setManageSeatsOpen(true);
            }}
          >
            Manage Seats
          </Button>
          <Button
            size="icon"
            variant="outline"
            onClick={() => {
              const ok = window.confirm(
                `Delete flight ${row.flightNo} on ${row.flightDate}? This also removes its seats.`,
              );
              if (!ok) return;
              deleteFlight.mutate({
                flightNo: row.flightNo,
                flightDate: row.flightDate,
              });
            }}
            aria-label={`Delete ${row.flightNo}`}
          >
            <Trash2 className="size-4" />
          </Button>
        </div>
      ),
      className: "w-[180px]",
    },
  ];

  const seatColumns: Column<FlightSeat>[] = [
    {
      key: "seatNo",
      header: "Seat",
      sortable: true,
      accessor: (row) => row.seatNo,
      cell: (row) => (
        <span className="font-mono text-xs font-semibold">{row.seatNo}</span>
      ),
    },
    {
      key: "seatClass",
      header: "Class",
      sortable: true,
      accessor: (row) => row.seatClass,
      cell: (row) => <span>{titleCaseStatus(row.seatClass)}</span>,
    },
    {
      key: "fare",
      header: "Fare",
      sortable: true,
      accessor: (row) => row.fare,
      cell: (row) => <span>{`INR ${row.fare.toFixed(2)}`}</span>,
    },
    {
      key: "occupancy",
      header: "Occupancy",
      sortable: true,
      accessor: (row) => row.occupancyStatus,
      cell: (row) => (
        <StatusPill tone={seatStatusTone(row.occupancyStatus)}>
          {titleCaseStatus(row.occupancyStatus)}
        </StatusPill>
      ),
    },
    {
      key: "seatActions",
      header: "Action",
      accessor: (row) => row.seatNo,
      cell: (row) => (
        <div onClick={(e) => e.stopPropagation()}>
          <Button
            size="sm"
            variant="outline"
            disabled={
              row.occupancyStatus === "BOOKED" ||
              removeSeat.isPending ||
              !selectedFlight
            }
            onClick={() => {
              if (!selectedFlight) return;
              const ok = window.confirm(
                `Remove seat ${row.seatNo} from ${selectedFlight.flightNo}?`,
              );
              if (!ok) return;
              removeSeat.mutate({
                flightNo: selectedFlight.flightNo,
                seatNo: row.seatNo,
              });
            }}
          >
            Remove
          </Button>
        </div>
      ),
      className: "w-[130px]",
    },
  ];

  return (
    <PageContainer>
      <PageHeader
        title="Flight Management"
        description="Staff/Admin controls for flight CRUD, lifecycle status updates, and seat inventory."
        breadcrumbs={[{ label: "Operations" }, { label: "Flight Management" }]}
        actions={
          <div className="flex items-center gap-2">
            <Button size="sm" onClick={() => setAddFlightOpen(true)}>
              <Plus className="size-4" /> Add Flight
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                refetch();
                if (selectedFlight) refetchSeats();
              }}
              disabled={isFetching || isSeatsFetching}
            >
              <RefreshCw
                className={`size-4 ${
                  isFetching || isSeatsFetching ? "animate-spin" : ""
                }`}
              />{" "}
              Refresh
            </Button>
          </div>
        }
      />

      <div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Plane className="size-4 text-brand-sky" /> Total Flights
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {rows.length}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Plane className="size-4 text-success" /> Scheduled
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {scheduledCount}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Plane className="size-4 text-warning" /> Active / Boarding
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {activeCount}
          </p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="mb-1 flex items-center gap-2 text-xs text-muted-foreground">
            <Plane className="size-4 text-destructive" /> Delayed + Cancelled
          </p>
          <p className="font-display text-2xl font-bold tabular-nums">
            {delayedCount + cancelledCount}
          </p>
        </div>
      </div>

      <div className="mb-4 relative max-w-sm">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search by flight, route or status..."
          className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
        />
      </div>

      {isError ? (
        <ErrorState title="Couldn't load flights" onRetry={() => refetch()} />
      ) : isLoading ? (
        <Skeleton className="h-96 w-full rounded-xl" />
      ) : (
        <DataTable
          data={filteredFlights}
          columns={flightColumns}
          rowKey={(row) => flightKey(row)}
          emptyState={
            <EmptyState
              icon={Plane}
              title="No flights found"
              description="Add a flight to start managing schedules and seat inventory."
            />
          }
        />
      )}

      <Dialog open={addFlightOpen} onOpenChange={setAddFlightOpen}>
        <DialogContent className="sm:max-w-2xl">
          <DialogHeader>
            <DialogTitle>Add Flight</DialogTitle>
            <DialogDescription>
              Fill route, operating date, and schedule times. Default seats can be
              auto-created for Business, Premium Economy, and Economy.
            </DialogDescription>
          </DialogHeader>

          <div className="grid gap-4 py-1 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="add-flight-number">Flight Number</Label>
              <Input
                id="add-flight-number"
                placeholder="e.g. UA401"
                value={createForm.flightNo}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, flightNo: e.target.value }))
                }
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="add-flight-date">Flight Operating Date</Label>
              <Input
                id="add-flight-date"
                type="date"
                value={createForm.flightDate}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, flightDate: e.target.value }))
                }
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="add-flight-origin">Origin Airport Code</Label>
              <Input
                id="add-flight-origin"
                placeholder="e.g. BLR"
                value={createForm.origin}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, origin: e.target.value }))
                }
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="add-flight-destination">Destination Airport Code</Label>
              <Input
                id="add-flight-destination"
                placeholder="e.g. DEL"
                value={createForm.destination}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, destination: e.target.value }))
                }
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="add-flight-departure">Scheduled Departure Date & Time</Label>
              <Input
                id="add-flight-departure"
                type="datetime-local"
                value={createForm.departure}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, departure: e.target.value }))
                }
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="add-flight-arrival">Scheduled Arrival Date & Time</Label>
              <Input
                id="add-flight-arrival"
                type="datetime-local"
                value={createForm.arrival}
                onChange={(e) =>
                  setCreateForm((prev) => ({ ...prev, arrival: e.target.value }))
                }
              />
            </div>
          </div>

          <div className="rounded-lg border border-border bg-muted/20 p-3">
            <Label className="flex items-center gap-2 text-sm">
              <Switch
                checked={createForm.createDefaultSeats}
                onCheckedChange={(checked) =>
                  setCreateForm((prev) => ({ ...prev, createDefaultSeats: checked }))
                }
              />
              Create default seats (Business, Premium Economy, Economy)
            </Label>
          </div>

          <DialogFooter>
            <Button variant="outline" onClick={() => setAddFlightOpen(false)}>
              Cancel
            </Button>
            <Button onClick={submitCreateFlight} disabled={createFlight.isPending}>
              <Plus className="size-4" /> Add Flight
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Dialog open={manageSeatsOpen} onOpenChange={setManageSeatsOpen}>
        <DialogContent className="sm:max-w-4xl">
          <DialogHeader>
            <DialogTitle>Manage Seats</DialogTitle>
            <DialogDescription>
              {selectedFlight
                ? `Flight ${selectedFlight.flightNo} on ${selectedFlight.flightDate}`
                : "Select a flight from the table to manage its seats."}
            </DialogDescription>
          </DialogHeader>

          {!selectedFlight ? (
            <EmptyState
              icon={Armchair}
              title="No flight selected"
              description="Use Manage Seats on a flight row first."
            />
          ) : (
            <>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                <div className="space-y-2">
                  <Label htmlFor="seat-number">Seat Number</Label>
                  <Input
                    id="seat-number"
                    placeholder="e.g. E13"
                    value={seatForm.seatNo}
                    onChange={(e) =>
                      setSeatForm((prev) => ({ ...prev, seatNo: e.target.value }))
                    }
                  />
                </div>

                <div className="space-y-2">
                  <Label htmlFor="seat-class">Seat Class</Label>
                  <Select
                    value={seatForm.seatClass}
                    onValueChange={(value) =>
                      setSeatForm((prev) => ({ ...prev, seatClass: value as SeatClass }))
                    }
                  >
                    <SelectTrigger id="seat-class">
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {SEAT_CLASS_OPTIONS.map((seatClass) => (
                        <SelectItem key={seatClass} value={seatClass}>
                          {titleCaseStatus(seatClass)}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>

                <div className="space-y-2">
                  <Label htmlFor="seat-fare">Seat Fare (INR)</Label>
                  <Input
                    id="seat-fare"
                    type="number"
                    min={0}
                    step="0.01"
                    placeholder="0.00"
                    value={seatForm.fare}
                    onChange={(e) =>
                      setSeatForm((prev) => ({ ...prev, fare: e.target.value }))
                    }
                  />
                </div>

                <div className="flex items-end">
                  <Button
                    className="w-full"
                    onClick={submitAddSeat}
                    disabled={addSeat.isPending}
                  >
                    <Plus className="size-4" /> Add Seat
                  </Button>
                </div>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                <div className="relative w-full max-w-sm">
                  <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
                  <input
                    value={seatQuery}
                    onChange={(e) => setSeatQuery(e.target.value)}
                    placeholder="Search seats by seat no or class..."
                    className="h-9 w-full rounded-lg border border-input bg-input-background pl-9 pr-3 text-sm outline-none focus:border-brand-sky focus:ring-2 focus:ring-brand-sky/20"
                  />
                </div>

                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => refetchSeats()}
                  disabled={isSeatsFetching}
                >
                  <RefreshCw
                    className={`size-4 ${isSeatsFetching ? "animate-spin" : ""}`}
                  />{" "}
                  Refresh Seats
                </Button>
              </div>

              <div className="mt-4">
                {isSeatsError ? (
                  <ErrorState
                    title="Couldn't load seats"
                    onRetry={() => refetchSeats()}
                  />
                ) : isSeatsLoading ? (
                  <Skeleton className="h-72 w-full rounded-xl" />
                ) : (
                  <DataTable
                    data={filteredSeats}
                    columns={seatColumns}
                    rowKey={(row) => row.seatNo}
                    emptyState={
                      <EmptyState
                        icon={Armchair}
                        title="No seats found"
                        description="Add seats for this flight or adjust your search."
                      />
                    }
                  />
                )}
              </div>
            </>
          )}
        </DialogContent>
      </Dialog>
    </PageContainer>
  );
}
