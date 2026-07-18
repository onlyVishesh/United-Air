┌─────────────────────────────────────┐
│ 1. uniterAir.sql (SEPARATE DB)    │ (Independent - own database + database setup)
│    └─ Creates: vectordb.vector_store│
│    └─ NOTE: Runs on separate DB     │
└─────────────────────────────────────┘

┌─────────────────────────────────────┐
│ 2. flights.sql                      │ (Independent - base reference table)
│    └─ Creates: flights              │
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│ 3. seats.sql                        │ (Depends on flights)
│    └─ Creates: seats                │ FK: flight_no → flights
│    └─ FKs: flights.flight_no        │
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│ 4. bookings-users.sql               │ (Depends on flights)
│    ├─ Creates: users (independent)  │
│    └─ Creates: bookings             │ FKs: users.user_id, flights
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│ 5. escalations.sql                  │ (Depends on users & bookings)
│    └─ Creates: escalations          │ FKs: users.user_id, bookings.pnr
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│ 6. kb.sql                           │ (Independent - internal FK only)
│    ├─ Creates: kb_documents         │
│    └─ Creates: kb_chunks            │ FK: kb_documents (self-contained)
└─────────────────────────────────────┘

