# KB-02: Check-In, Boarding, and Travel Documents

**Document ID:** KB_02_Check_In_Boarding_And_Travel_Documents  
**Audience:** Passengers, Airline Staff  
**Version:** 1.0  

---

## 1. Online Check-In Eligibility & Window
- **System Eligibility Rule:** Online check-in by PNR (`checkInByPnr`) is permitted **only when the associated flight's operational status is `CHECKIN_IN_PROGRESS`** (for example, `UA102` when marked `CHECKIN_IN_PROGRESS`).
- **Booking Prerequisite:** The booking must be in `CONFIRMED` status. Bookings in `REFUND_REQUESTED`, `REFUND_INITIATED`, or `REFUNDED` status are not eligible for check-in.
- **Outcome:** Upon successful check-in, the booking status is updated from `CONFIRMED` to `CHECKED_IN`.
- **Standard Check-In Window:** Online check-in opens **24 hours** before scheduled departure and closes **60 minutes** prior to departure for domestic flights. Airport counter check-in closes **45 minutes** before departure.

---

## 2. Boarding Rules & Cutoffs
- **Boarding Start:** Boarding typically begins **40 minutes** before departure (`BOARDING` status).
- **Gate Closure:** Boarding gates close strictly **15 minutes** before scheduled departure. Passengers arriving after gate closure may be offloaded and subject to rebooking or no-show rules.
- **Boarding Priority:**
  1. Passengers requiring special assistance (`WCHR`, `WCHC`, `WCHW`, `UM`, `MEDA`)
  2. `BUSINESS` class passengers and top-tier Frequent Flyer members
  3. `PREM_ECO` (Premium Economy) passengers
  4. `ECO` (Economy) passengers by seat row

---

## 3. Required Travel Documents
- **Domestic Travel:** Passengers aged 18 and older must present a valid, government-issued photo ID (e.g., REAL ID-compliant driver's license, state ID, or valid passport) at security and boarding.
- **Minors:** Passengers under 18 traveling with an adult do not require a separate government photo ID on domestic routes; Unaccompanied Minors (`UM`) must carry guardian authorization and contact documentation.
- **Name Matching:** The name on the booking must match the government-issued photo ID. Minor spelling corrections may be handled by `AIRLINE_STAFF` prior to check-in.

---

## 4. Flight Status Verification
Passengers can check live flight status (`SCHEDULED`, `ON_TIME`, `CHECKIN_IN_PROGRESS`, `BOARDING`, `DELAYED`, `DEPARTED`, `ARRIVED`, `DIVERTED`, `CANCELLED`) by providing the **flight number** (e.g., `UA101`) and **travel date** (`YYYY-MM-DD`).
