# KB-04: Cancellation, Refund, and Rescheduling Policy

**Document ID:** KB_04_Cancellation_Refund_And_Rescheduling  
**Audience:** Passengers, Airline Staff, Admin  
**Version:** 1.0  

---

## 1. Cancellation & Refund Workflow
UnitedAir **never deletes** booking records on cancellation. Instead, cancelling a booking transitions its status so it remains auditable:
1. **Passenger Request (`cancelBooking`):** Sets booking status from `CONFIRMED` (or `CHECKED_IN` if eligible) to `REFUND_REQUESTED` and releases the occupied seat back to `EMPTY`.
2. **Staff/Admin Processing:** Airline Staff or Admin reviews the request, updates status to `REFUND_INITIATED`, and upon completion sets status to `REFUNDED`.

---

## 2. Refund Eligibility & Fee Schedule by Fare Class

| Seat / Fare Class | 24-Hour Risk-Free Cancellation | Cancellation >= 24h Before Departure | Cancellation < 24h Before Departure |
| :--- | :--- | :--- | :--- |
| `ECO` (Economy — $150 base) | 100% full refund (if booked >= 7 days prior) | $50 cancellation fee; remainder refunded | Non-refundable (travel credit minus $75 fee) |
| `PREM_ECO` (Premium Economy — $300 base) | 100% full refund | $25 cancellation fee; remainder refunded | 50% refund or full travel credit |
| `BUSINESS` (Business — $500 base) | 100% full refund | 100% full refund (no fee) | 100% full refund (no fee) |

- **Airline-Initiated Cancellation (`CANCELLED` flight) or Major Delay (>= 3 hours):** Passengers in **all** fare classes (`ECO`, `PREM_ECO`, `BUSINESS`) are entitled to a **100% full refund** to the original payment method or complimentary rebooking on the next available flight.
- **Processing Time:** Approved refunds are typically credited within **5–7 business days** to the original payment method.

---

## 3. Refund Override Policy (Staff / Admin Only)
- `AIRLINE_STAFF` and `ADMIN` users may invoke `overrideRefund(pnr, approvedAmount, reason)` to approve an exceptional or full refund (e.g., medical emergency, bereavement, schedule disruption, or service recovery).
- **Mandatory Audit:** Every refund override must include an `approvedAmount` and a documented `reason`, which is recorded in the audit trail. Passengers cannot self-approve refund overrides.

---

## 4. Flight Rescheduling Policy (`rescheduleFlight`)
- **Eligibility:** Bookings in `CONFIRMED` status may be rescheduled to a different flight number (`newFlightNo`), travel date (`newFlightDate`), and available seat (`preferredSeatNo`).
- **Seat & Fare Adjustment:**
  - The old seat is released (`EMPTY`) and the new seat is marked `BOOKED`.
  - If the new seat/class has a higher fare (e.g., `ECO` $150 → `PREM_ECO` $300 or `BUSINESS` $500), the passenger pays the **fare difference**.
  - Change fees: **$0** for `BUSINESS`, **$25** for `PREM_ECO`, **$50** for `ECO` (waived during airline-initiated schedule changes).

---

## 5. Refund Denials & Disputes
If a passenger's refund request is denied or disputed, the passenger or staff member may escalate the case with issue type `REFUND_DENIAL` or `BOOKING_DISPUTE` to `CUSTOMER_SUPPORT_MANAGER` or `DGCA_GRIEVANCE_OFFICER`.
