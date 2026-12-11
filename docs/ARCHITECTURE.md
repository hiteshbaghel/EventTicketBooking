# Architecture: Event Ticket Booking System

## 1. Stack
| Part | Choice |
|---|---|
| API | Python 3.12, FastAPI, Pydantic v2 |
| Data | PostgreSQL, SQLAlchemy 2.0 (sync), Alembic |
| Auth | JWT (PyJWT), Argon2 hashing (pwdlib) |
| Tests | pytest, pytest-cov, FastAPI TestClient |
| UI | React, Vite, Tailwind, React Router, Vitest, React Testing Library, MSW |

## 2. Layers
```
React SPA --HTTP/JSON--> Routers --> Services --> Repository interfaces
                         (HTTP)      (rules)             ^
                                              SQLAlchemy repositories --> PostgreSQL
```
Routers parse requests only. Services hold business rules and never import FastAPI.
Repositories hold queries only.

## 3. Folders
```
backend/
  app/
    main.py
    core/          config.py, security.py, clock.py, errors.py
    domain/        models.py, enums.py, exceptions.py
    repositories/  interfaces.py, sqlalchemy_repos.py, unit_of_work.py
    services/      auth_service.py, event_service.py, booking_service.py
    api/           deps.py, auth.py, events.py, bookings.py
    schemas/       auth.py, event.py, booking.py
    scripts/       seed_admin.py
  alembic/
  tests/           unit/, integration/, fakes.py, conftest.py
frontend/src/      api/, auth/, features/{events,bookings,admin}/, components/
docs/  prompts/  README.md
```

## 4. Database schema
**users**: id UUID PK, name, email UNIQUE (stored lowercase), password_hash,
role (`user`|`admin`), created_at

**events**: id UUID PK, event_code UNIQUE (stored uppercase), name, venue,
category (`concert`|`conference`|`sports`|`theatre`), starts_at TIMESTAMPTZ (indexed),
ticket_price NUMERIC(10,2) CHECK >= 0, seats_available INT CHECK >= 0

**bookings**: id UUID PK, user_id FK (indexed), event_id FK ON DELETE RESTRICT,
tickets INT CHECK >= 1, unit_price NUMERIC(10,2), total_price NUMERIC(12,2),
status (`confirmed`|`cancelled`), booked_at, cancelled_at NULL

Money uses `Decimal`, never `float`. All times are UTC and timezone-aware.

## 5. API
| Method and path | Access | Success | Errors |
|---|---|---|---|
| POST /api/auth/register | public | 201 | 409, 422 |
| POST /api/auth/login | public | 200 token + user | 401 |
| GET /api/events | user | 200 | 401 |
| GET /api/events/search | user | 200 | 422 |
| POST /api/events | admin | 201 | 403, 409, 422 |
| PUT /api/events/{id} | admin | 200 | 403, 404, 409, 422 |
| DELETE /api/events/{id} | admin | 204 | 403, 404, 409 |
| POST /api/events/{id}/book | user | 201 | 404, 409, 422 |
| POST /api/events/{id}/add-seats | admin | 200 | 403, 404, 422 |
| GET /api/bookings/me | user | 200 | 401 |
| POST /api/bookings/{id}/cancel | owner | 200 | 403, 404, 409 |

Declare `/search` before any `/{id}` route. Search filters: name, venue, category,
date_from, date_to, min_price, max_price (combined with AND).

## 6. Service methods
- AuthService: `register`, `login`
- EventService: `create`, `list_upcoming`, `search`, `update`, `delete`, `add_seats`
- BookingService: `book`, `list_for_user`, `cancel`

## 7. Concurrency
Booking runs in one transaction:
```sql
UPDATE events SET seats_available = seats_available - :n
WHERE id = :id AND seats_available >= :n AND starts_at > :now
RETURNING ticket_price;
```
No row returned: find the reason (not found, started, not enough seats) and raise it.
Otherwise insert the booking using the returned price.

Cancel: check owner and start time, then
`UPDATE bookings SET status='cancelled' WHERE id=:id AND status='confirmed'`.
Only if one row changed, add the seats back in the same transaction.

## 8. Design patterns
- **Repository**: services depend on interfaces, so unit tests use in-memory fakes.
- **Unit of Work**: one commit or rollback covers seats and booking together.
- **Service layer**: all business rules in one testable place.
- **Dependency injection**: FastAPI `Depends` supplies repositories and the clock.

## 9. SOLID
- S: router, service and repository each have one job.
- O: a new search filter extends `EventFilter` and the query builder, not the routers.
- L: fake and SQLAlchemy repositories behave the same behind one interface.
- I: separate User, Event and Booking repository interfaces.
- D: services depend on `Protocol` interfaces and `Clock`, not on SQLAlchemy or `datetime.now`.

## 10. Decisions and trade-offs
| Decision | Reason | Cost |
|---|---|---|
| Sync SQLAlchemy | Simpler to test and explain | Less throughput than async |
| PostgreSQL in integration tests | Same behaviour as production | Needs Docker |
| Block deleting events with bookings (409) | Keeps booking history | Admin cannot remove them |
| Admin created by seed script | No role escalation through the API | One setup step |
| JWT in localStorage | Simple for an SPA | Exposed if there is an XSS bug |
| Lists show upcoming events only | Matches the dashboard need | Past events appear only in My Bookings |

Later: pagination, refresh tokens, httpOnly cookies, event cancellation.

## 11. Payments (EXT-01)
`PaymentGateway` interface (`charge`, `refund`) with `MockPaymentGateway`.
Table **payments**: id, booking_id FK UNIQUE, amount, status (`paid`|`refunded`), reference, created_at.
Booking: reserve seats, charge, save booking and payment, commit. Decline: rollback, 402.
The request `{"tickets": 2}` keeps working. A real gateway would need a pending state,
idempotency key and webhook, because external calls cannot be rolled back.

## 12. Logging (EXT-02)
JSON logs to stdout. Middleware adds request id, method, path, status, duration.
Services log booking, cancel and payment events with ids. Never log passwords or tokens.

## 13. CORS (EXT-04)
`CORS_ORIGINS` is a comma-separated env value; never `*`.
- local: `http://localhost:5173`
- production: `https://events.hiteshbaghel.in`
Frontend uses `VITE_API_URL` per environment.

## 14. Deployment (EXT-03)
See DEPLOYMENT.md.
