# KB-07: Airline Staff Operations and Compliance

**Document ID:** KB_07_Airline_Staff_Operations_And_Compliance  
**Audience:** Airline Staff, Admin  
**Version:** 1.0  

---

## 1. Role-Based Access Control (RBAC)
UnitedAir enforces strict role separation across all API endpoints, AI tools, and UI views:

| Role | Permitted Operations |
| :--- | :--- |
| `PASSENGER` | View own bookings (`/api/bookings/my`), search flights, book seats, check in (`CHECKIN_IN_PROGRESS`), update own seat, reschedule/cancel own PNR, add SSRs, raise escalations. |
| `AIRLINE_STAFF` | All passenger capabilities plus: manage any booking (`/api/bookings/manage`, status updates), manage flights & seats (`/api/flights`), view/update escalations (`/api/escalations`), view/delete audit logs (`/api/audit`), list KB documents (`/api/kb/documents`), invoke `overrideRefund` and `manageOverbooking`. |
| `ADMIN` | All staff capabilities plus: ingest/delete KB documents (`/api/kb/ingest`, `/api/kb/documents/{id}`), view user directory (`/api/admin/users`), view conversation metrics (`/api/admin/metrics/conversations`). |

---

## 2. Flight & Seat Management Procedures
- **Flight Status Transitions:** Staff/Admin must update flight status to `CHECKIN_IN_PROGRESS` to open online check-in, `BOARDING` when gate boarding begins, `DEPARTED` at pushback, `ARRIVED` on landing, and `DELAYED` / `DIVERTED` / `CANCELLED` during irregular operations (IROPS).
- **Seat Inventory:** Staff/Admin may add or remove seats on a flight (`POST /api/flights/{flightNo}/seats`, `DELETE /api/flights/{flightNo}/seats/{seatNo}`).

---

## 3. Overbooking Management (`manageOverbooking`)
When a flight is overbooked or requires seat recovery:
1. Staff/Admin runs `manageOverbooking(flightNo, flightDate, requiredSeats)` to evaluate capacity and identify offload candidates.
2. **Volunteer Solicitation First:** Always solicit volunteers before any involuntary denied boarding (IDB).
3. **Priority Protection:** Never offload passengers with `UM`, `MEDA`, `WCHR`/`WCHC`/`WCHW`, `BUSINESS` class, or `CHECKED_IN` status ahead of un-checked-in `ECO` passengers.
4. **Compensation:** Involuntary denied boarding requires rebooking on the next available flight plus statutory compensation (up to 200%–400% of one-way fare depending on arrival delay).

---

## 4. Refund Overrides & Audit Compliance
- Staff/Admin may execute `overrideRefund(pnr, approvedAmount, reason)` for documented service-recovery or regulatory cases.
- **Audit Trail:** All AI tool calls, routing decisions, and booking/escalation mutations are logged with `sessionId`, `actorRole`, `pnr`, and timestamp for compliance review.

---

## 5. Responsible AI & Data Privacy Guardrails
- **PII Redaction:** Passenger PII (names, emails, phone numbers, card/passport numbers) is redacted before intent classification and Knowledge Base RAG queries.
- **Prompt Injection & Content Safety:** Incoming prompts and generated outputs are screened by `InjectionDetector`, `ContentSafetyFilter`, and `BiasChecker`.
- **No Hallucination:** Agents must report only verified database/tool outputs or grounded KB citations. When no policy or data matches, escalate rather than fabricating fees or rules.
