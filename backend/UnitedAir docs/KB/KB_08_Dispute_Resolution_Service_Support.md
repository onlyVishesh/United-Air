# KB-08: Dispute Resolution and Customer Service Support

**Document ID:** KB_08_Dispute_Resolution_Service_Support  
**Audience:** Passengers, Airline Staff, Admin  
**Version:** 1.0  

---

## 1. When to Escalate
If an issue cannot be resolved through standard self-service or policy lookup—or when a passenger explicitly requests a manager, reports a dispute, or alleges fraud—the assistant **must** create a formal escalation ticket using `EscalationTool` rather than issuing an unrecorded apology.

### Supported Issue Types (`issueType`)
- `BOOKING_DISPUTE` — Seat assignment conflicts, involuntary offload/overbooking disputes, fare discrepancies, or schedule-change disagreements.
- `REFUND_DENIAL` — Denied or delayed refund requests, cancellation fee disputes, or airline-cancelled flight compensation claims.
- `FRAUD_ALLEGATION` — Unauthorized bookings, suspected account compromise, or fraudulent charges.
- `OTHER` — Baggage loss/damage claims, special-assistance service failures, or general formal complaints.

---

## 2. Escalation Routing Targets (`target`)
Every escalation is routed to one of two official resolution authorities:
1. **`CUSTOMER_SUPPORT_MANAGER`** — Default target for operational complaints, booking disputes, baggage claims, and first-level refund denial reviews.
2. **`DGCA_GRIEVANCE_OFFICER`** — Regulatory grievance authority for unresolved statutory/compliance disputes, repeated refund denials, denied-boarding compensation complaints, or formal fraud/safety escalations.

---

## 3. Escalation Lifecycle & SLA
Escalations are persisted in the `escalations` table with `escalation_id`, `passenger_user_id`, `raised_by_user_id`, `pnr`, `issue_type`, `summary`, `conversation_history`, `target`, and `status`:

| Status (DB) | API Alias | Meaning | Target SLA |
| :--- | :--- | :--- | :--- |
| `OPEN` | `OPEN` | Newly created ticket awaiting triage | Initial acknowledgment immediately with ticket ID |
| `IN_REVIEW` | `IN_PROGRESS` | Assigned to Customer Support Manager or Grievance Officer | First substantive update within **24 hours** |
| `RESOLVED` | `RESOLVED` | Issue resolved and resolution documented | Target closure within **3–5 business days** |
| `REJECTED` | `CLOSED` | Escalation closed as invalid or duplicate | Closure note provided to passenger |

---

## 4. Passenger & Staff Guidelines
- **Providing Context:** Always include the relevant 6-character `pnr` (e.g., `PNR001`) and a clear `summary` of the dispute when creating an escalation.
- **Staff Review:** `AIRLINE_STAFF` and `ADMIN` users can filter escalations by `status`, `issueType`, `passengerUserId`, or `pnr`, and update status via `PATCH /api/escalations/{escalationId}/status`.
- **Fraud Allegations:** Any `FRAUD_ALLEGATION` ticket must be prioritized immediately (`IN_REVIEW`), and affected PNRs should be frozen from self-service modification until verified by `AIRLINE_STAFF`.
