# Architecture

    React + Tailwind (Vercel) — hiteshbaghel/EventTicketBookingFrontend
            | HTTPS, Strict CORS, JSON, Stateless JWT
    Spring Boot 4.2 API (Render Docker) — hiteshbaghel/EventTicketBooking
      RequestIdFilter -> JwtAuthenticationFilter -> Controller -> Service -> Repository
            | JPA / Hibernate, HikariCP, Encrypted TLS/SSL (?sslmode=require)
    PostgreSQL (AWS RDS Managed Database)

- **Live Frontend (Vercel):** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)
- **Live Backend API (Render):** [https://eventticketbooking-4.onrender.com](https://eventticketbooking-4.onrender.com)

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
