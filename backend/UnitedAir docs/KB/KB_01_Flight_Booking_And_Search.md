# KB-01: Flight Booking and Search Policy

**Document ID:** KB_01_Flight_Booking_And_Search  
**Audience:** Passengers, Airline Staff, Admin  
**Version:** 1.0  

---

## 1. Overview
UnitedAir operates scheduled domestic flights across major US hubs. Passengers and airline staff can search available flights, inspect seat availability and fares, create new bookings, and retrieve existing reservations using a 6-character Passenger Name Record (PNR) such as `PNR001`.

---

## 2. Active Flight Network & Routes
UnitedAir operates the following scheduled routes (all times in local 24-hour format):

| Flight No | Origin | Destination | Sample Scheduled Date | Departure | Arrival |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `UA101` | `JFK` (New York) | `LAX` (Los Angeles) | `2026-11-01` | 08:00 | 11:00 |
| `UA102` | `LAX` (Los Angeles) | `JFK` (New York) | `2026-11-01` | 12:00 | 20:00 |
| `UA201` | `ORD` (Chicago) | `MIA` (Miami) | `2026-11-02` | 09:30 | 13:30 |
| `UA202` | `MIA` (Miami) | `ORD` (Chicago) | `2026-11-02` | 14:30 | 18:30 |
| `UA301` | `DFW` (Dallas) | `SEA` (Seattle) | `2026-11-03` | 07:45 | 10:45 |
| `UA302` | `SEA` (Seattle) | `DFW` (Dallas) | `2026-11-03` | 11:45 | 15:45 |
| `UA401` | `SFO` (San Francisco) | `DEN` (Denver) | `2026-11-04` | 11:30 | 09:30 |
| `UA402` | `DEN` (Denver) | `SFO` (San Francisco) | `2026-11-04` | 10:30 | 12:30 |
| `UA501` | `ATL` (Atlanta) | `BOS` (Boston) | `2026-11-05` | 08:15 | 11:45 |
| `UA502` | `BOS` (Boston) | `ATL` (Atlanta) | `2026-11-05` | 13:00 | 16:30 |

---

## 3. Flight Search Rules
- **Search Parameters:** Flights can be searched by 3-letter IATA origin/destination airport codes (e.g., `JFK` to `LAX`), flight number (e.g., `UA101`), or travel date (`YYYY-MM-DD`).
- **Flight Statuses:** Flights may have one of the following operational statuses:
  - `SCHEDULED` — Flight is planned and open for booking.
  - `ON_TIME` — Operating on schedule.
  - `CHECKIN_IN_PROGRESS` — Online check-in is currently open for this flight.
  - `BOARDING` — Boarding is underway at the gate.
  - `DELAYED` — Departure/arrival is delayed.
  - `DEPARTED` — Flight has departed.
  - `ARRIVED` — Flight has landed at destination.
  - `DIVERTED` — Flight has been diverted to an alternate airport.
  - `CANCELLED` — Flight is cancelled; eligible for rebooking or full refund.

---

## 4. Creating a Booking
- **Required Information:** Flight number (`flightNo`), travel date (`YYYY-MM-DD`), and seat number (`seatNo`, e.g., `1A`, `2B`, `3A`).
- **Seat Availability:** Only seats with occupancy status `EMPTY` can be booked. Once booked, the seat status changes to `BOOKED`.
- **PNR Issuance:** Each confirmed booking receives a unique PNR (e.g., `PNR001`) and starts in status `CONFIRMED`.
- **Ownership & Access Control:**
  - `PASSENGER` users can view their own bookings (`myBookings`) and retrieve/modify only PNRs mapped to their `userId`.
  - `AIRLINE_STAFF` and `ADMIN` users can retrieve and manage any passenger PNR.

---

## 5. Booking Lifecycle Statuses
A booking transitions through the following statuses:
- `CONFIRMED` — Active, paid reservation.
- `PROCESSING` — Temporary processing state during operational updates.
- `CHECKED_IN` — Passenger has completed check-in.
- `REFUND_REQUESTED` — Passenger requested cancellation/refund.
- `REFUND_INITIATED` — Staff/Admin initiated refund payout.
- `REFUNDED` — Refund completed; seat is released back to `EMPTY`.
