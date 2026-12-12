# Architecture

    React + Tailwind (Vercel)
            | HTTPS, JSON, JWT
    Spring Boot API (Render or Heroku)
      Security filter -> Controller -> Service -> Repository
            | JPA / Hibernate, TLS
    PostgreSQL (AWS RDS)

## Folders (package by feature)
    backend/src/main/java/com/hitesh/tickets/
      auth/  event/  booking/  payment/  audit/  common/
    frontend/src/
      api/  features/{auth,events,bookings,admin}/  components/  routes/

## Key decisions
- Money: BigDecimal. Time: Instant (UTC).
- Booking, cancel and add-seats lock the event row (PESSIMISTIC_WRITE) in one transaction.
- Flyway owns the schema; Hibernate only validates it.
- Every request gets a request ID used in logs.
