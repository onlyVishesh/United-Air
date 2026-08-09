# KB-05: Seat Selection, Fare Classes, and Pricing

**Document ID:** KB_05_Seat_Selection_Fare_Classes_And_Pricing  
**Audience:** Passengers, Airline Staff  
**Version:** 1.0  

---

## 1. Cabin Classes & Standard Pricing
UnitedAir offers three cabin/seat classes across its fleet (`UA101`–`UA502`):

| Seat Class | Enum Code | Standard Seat Rows | Standard Base Fare | Key Amenities |
| :--- | :--- | :--- | :--- | :--- |
| **Economy** | `ECO` | Row 3+ (`3A`, `3B`, ...) | **$150.00** | Standard legroom, 1 carry-on (7 kg) + 1 checked bag (23 kg), complimentary non-alcoholic beverages |
| **Premium Economy** | `PREM_ECO` | Row 2 (`2A`, `2B`, ...) | **$300.00** | Extra legroom, priority boarding, 1 carry-on (10 kg) + 2 checked bags (23 kg each), enhanced meal service |
| **Business Class** | `BUSINESS` | Row 1 (`1A`, `1B`, ...) | **$500.00** | Lie-flat/wide-pitch seating, lounge access, priority check-in & boarding, 2 carry-ons (12 kg each) + 2 checked bags (32 kg each), full dining |

---

## 2. Seat Map & Occupancy Rules
- **Occupancy Statuses:** Every seat on a flight is tracked as either `EMPTY` (available for booking or seat change) or `BOOKED` (assigned to an active booking).
- **Seat Naming Convention:**
  - Row `1` (`1A`, `1B`): `BUSINESS`
  - Row `2` (`2A`, `2B`): `PREM_ECO`
  - Row `3` (`3A`, `3B`): `ECO`
  - Prefixed requests (e.g., `B*` → `BUSINESS`, `P*` → `PREM_ECO`, `E*` or `<row><A-F>` → `ECO`) are mapped to the corresponding cabin class when selecting a candidate seat.

---

## 3. Seat Selection & Seat Changes (`updateSeat`)
- **At Booking:** Passengers select any `EMPTY` seat on the target flight. The booking's fare is locked to the selected seat's fare (`$150.00`, `$300.00`, or `$500.00`).
- **Post-Booking Seat Change (`updateSeat`):**
  - Passengers may change their seat on a `CONFIRMED` booking to another `EMPTY` seat on the same flight.
  - The previous seat is released back to `EMPTY`, and the new seat becomes `BOOKED`.
  - **Upgrades:** Moving from `ECO` ($150) to `PREM_ECO` ($300) or `BUSINESS` ($500) updates the booking fare to the new seat's fare and charges the fare difference.
  - **Downgrades:** Moving to a lower cabin class updates the seat; any fare credit is subject to fare-class rules.
- **Access Control:** Passengers can only update seats on their own PNRs (`PASSENGER` ownership check); `AIRLINE_STAFF` and `ADMIN` can update seats for any booking.
