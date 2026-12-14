# Frontend API Contract & Design Guide

This document is the complete reference for building the standalone **React + Vite + Tailwind** frontend against the Spring Boot backend (`com.hitesh.tickets`). Every endpoint, field name, type, validation rule, enum value, and error shape below is verified directly against the implemented backend code.

---

## 1. Base Setup & Conventions

- **Frontend Repository:** [hiteshbaghel/EventTicketBookingFrontend](https://github.com/hiteshbaghel/EventTicketBookingFrontend)
- **Backend Repository:** [hiteshbaghel/EventTicketBooking](https://github.com/hiteshbaghel/EventTicketBooking)
- **Live Frontend URL:** [ETB — Event Ticket Booking System](https://event-ticket-booking-etb.vercel.app/)
- **Live Backend Base URL:** `https://eventticketbooking-4.onrender.com`
- **Local Backend Base URL:** `http://localhost:8080`
- **Frontend Env Variable:** `VITE_API_BASE_URL` (set to `https://eventticketbooking-4.onrender.com` in production, or `http://localhost:8080` locally; no trailing slash)
- **Allowed Origin (CORS):** Backend allows `ALLOWED_ORIGINS` (default `https://event-ticket-booking-etb.vercel.app`).
  - Allowed CORS methods: `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`
  - Allowed CORS headers: `Authorization`, `Content-Type`, `X-Request-Id`
  - Exposed CORS response headers: `X-Request-Id`
- **Authentication Header:** All endpoints except `POST /api/auth/register` and `POST /api/auth/login` require:
  ```http
  Authorization: Bearer <jwt-token>
  ```
- **Correlation Header (Optional):** You may send `X-Request-Id: <uuid-or-id>` (max 40 chars). The backend generates a UUID if omitted and always echoes `X-Request-Id` in the response headers.
- **Data Formats:**
  - **Timestamps (`Instant`, UTC):** ISO-8601 UTC strings, e.g. `"2032-08-15T18:30:00Z"`. Convert `<input type="datetime-local">` values to `.toISOString()` before sending, and format UTC strings to the user's local timezone in the UI.
  - **Money (`BigDecimal`):** Numeric JSON decimals with 2 fractional digits (e.g., `1250.00` or `500.0`). Format consistently in UI (e.g., `₹1,250.00` or `Number(val).toFixed(2)`).
  - **Whole Numbers (`Integer` / `int`):** `tickets`, `seats`, and `seatsAvailable` **must be JSON whole numbers** (`accept-float-as-int=false` is enabled in Spring Boot). Sending `1.5` returns `400 Bad Request`.

---

## 2. Enums

```ts
export type Role = "USER" | "ADMIN";

export type EventCategory = "CONCERT" | "CONFERENCE" | "SPORTS" | "THEATRE";

export type BookingStatus = "CONFIRMED" | "CANCELLED";
```

---

## 3. Uniform Error Response (`ApiError`)

Every `400`, `401`, `403`, `404`, and `409` response from the backend (including Spring Security filter errors and validation errors) returns the exact same JSON shape:

```json
{
  "status": 409,
  "message": "Not enough seats available",
  "requestId": "7c9e6679-7425-40de-944b-e07fc1f90ae7"
}
```

| HTTP Status | Meaning | Typical Frontend Handling |
| --- | --- | --- |
| `400` | Validation failure, malformed JSON, decimal for integer field, invalid date/price range | Show `message` inline on the form or alert banner |
| `401` | Missing/expired/invalid JWT, or wrong email/password on login | On login: show `"Invalid email or password"`. On protected calls: clear stored token/user and redirect to `/login` |
| `403` | Authenticated user lacks permission (`USER` calling Admin route, or non-owner calling `/cancel`) | Show `"Access denied"` / redirect away from admin view |
| `404` | Event or booking ID does not exist | Show `"Not found"` message and refresh list |
| `409` | Business rule conflict (duplicate email/code, insufficient seats, past/started event, double cancel, deleting event with bookings) | Display `message` clearly to the user and refresh event/booking data |

---

## 4. API Reference (All 12 Endpoints)

### 4.1 Auth Endpoints (`/api/auth`)

#### 1) `POST /api/auth/register`
- **Access:** Public (always creates role `USER`)
- **Request Body (`RegisterRequest`):**
  - `name`: required, non-blank, max 100 chars
  - `email`: required, non-blank, valid email, max 255 chars (trimmed & lowercased by backend)
  - `password`: required, non-blank, 6–100 chars
  ```json
  {
    "name": "Alice",
    "email": "alice@example.com",
    "password": "password123"
  }
  ```
- **Success (`201 Created` — `AuthResponse`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "name": "Alice",
    "email": "alice@example.com",
    "role": "USER"
  }
  ```
- **Errors:**
  - `400`: field validation errors (e.g. `"password: size must be between 6 and 100"`)
  - `409`: `{"status": 409, "message": "Email already registered", "requestId": "..."}` (case-insensitive)

---

#### 2) `POST /api/auth/login`
- **Access:** Public
- **Request Body (`LoginRequest`):**
  - `email`: required, non-blank, valid email
  - `password`: required, non-blank
  ```json
  {
    "email": "alice@example.com",
    "password": "password123"
  }
  ```
- **Success (`200 OK` — `AuthResponse`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "name": "Alice",
    "email": "alice@example.com",
    "role": "USER"
  }
  ```
- **Errors:**
  - `400`: missing/invalid email or blank password
  - `401`: `{"status": 401, "message": "Invalid email or password", "requestId": "..."}`

---

#### 3) `GET /api/auth/me`
- **Access:** Logged in (`USER` or `ADMIN`)
- **Request Body:** None
- **Success (`200 OK` — `MeResponse`):**
  > **Note:** `MeResponse` returns `id`, `email`, and `role` (it does **not** include `name`; `name` is returned on `register`/`login` `AuthResponse`).
  ```json
  {
    "id": 2,
    "email": "alice@example.com",
    "role": "USER"
  }
  ```
- **Errors:**
  - `401`: `{"status": 401, "message": "Authentication required", "requestId": "..."}`

---

### 4.2 Event Endpoints (`/api/events`)

#### 4) `GET /api/events`
- **Access:** Logged in (`USER` or `ADMIN`)
- **Behavior:** Returns **only upcoming events** (`startsAt > now`), ordered by `startsAt ASC`.
- **Success (`200 OK` — `EventResponse[]`):**
  ```json
  [
    {
      "id": 1,
      "eventCode": "ROCK-2026",
      "name": "Rock Night",
      "venue": "Mumbai Arena",
      "category": "CONCERT",
      "startsAt": "2030-05-01T18:00:00Z",
      "price": 1500.00,
      "seatsAvailable": 100
    }
  ]
  ```
- **Errors:** `401`

---

#### 5) `GET /api/events/search`
- **Access:** Logged in (`USER` or `ADMIN`)
- **Behavior:** Searches **upcoming events only** (`startsAt > now`), ordered by `startsAt ASC`. All query parameters are optional and combined with logical `AND`.
- **Query Parameters:**
  - `name` (`string`, optional): case-insensitive substring match
  - `venue` (`string`, optional): case-insensitive substring match
  - `category` (`EventCategory`, optional): `CONCERT` | `CONFERENCE` | `SPORTS` | `THEATRE`
  - `from` (`Instant` ISO-8601 UTC, optional): `startsAt >= from`
  - `to` (`Instant` ISO-8601 UTC, optional): `startsAt <= to`
  - `minPrice` (`number`, optional): `price >= minPrice`
  - `maxPrice` (`number`, optional): `price <= maxPrice`
- **Example Request:**
  ```http
  GET /api/events/search?name=rock&category=CONCERT&minPrice=500&maxPrice=2000&from=2030-01-01T00:00:00Z
  ```
- **Success (`200 OK` — `EventResponse[]`):** Same array item shape as `GET /api/events`.
- **Errors:**
  - `400`: `'from' must not be after 'to'`, `'minPrice' must not exceed 'maxPrice'`, or invalid enum/date/number format (`"Invalid value for parameter '...'"`)
  - `401`

---

#### 6) `POST /api/events`
- **Access:** `ADMIN` only
- **Request Body (`EventRequest`):**
  - `eventCode`: required, non-blank, max 30 chars (normalized to **UPPERCASE** by backend)
  - `name`: required, non-blank, max 150 chars
  - `venue`: required, non-blank, max 150 chars
  - `category`: required (`CONCERT` | `CONFERENCE` | `SPORTS` | `THEATRE`)
  - `startsAt`: required ISO-8601 UTC timestamp
  - `price`: required decimal `>= 0.00`
  - `seatsAvailable`: whole integer `>= 0`
  ```json
  {
    "eventCode": "rock-2026",
    "name": "Rock Night",
    "venue": "Mumbai Arena",
    "category": "CONCERT",
    "startsAt": "2030-05-01T18:00:00Z",
    "price": 1500.00,
    "seatsAvailable": 100
  }
  ```
- **Success (`201 Created` — `EventResponse`):**
  ```json
  {
    "id": 1,
    "eventCode": "ROCK-2026",
    "name": "Rock Night",
    "venue": "Mumbai Arena",
    "category": "CONCERT",
    "startsAt": "2030-05-01T18:00:00Z",
    "price": 1500.00,
    "seatsAvailable": 100
  }
  ```
- **Errors:** `400`, `401`, `403`, `409` (`"Event code already exists"`)

---

#### 7) `PUT /api/events/{id}`
- **Access:** `ADMIN` only
- **Request Body (`EventRequest`):** Same schema and validation as `POST /api/events`.
- **Success (`200 OK` — `EventResponse`):** Updated event JSON.
- **Errors:** `400`, `401`, `403`, `404` (`"Event not found"`), `409` (`"Event code already exists"`)

---

#### 8) `POST /api/events/{id}/add-seats`
- **Access:** `ADMIN` only
- **Request Body (`AddSeatsRequest`):**
  - `seats`: required whole integer `>= 1`
  ```json
  {
    "seats": 50
  }
  ```
- **Success (`200 OK` — `EventResponse`):** Updated event JSON with incremented `seatsAvailable`.
- **Errors:** `400` (`seats < 1`, null, or decimal), `401`, `403`, `404` (`"Event not found"`)

---

#### 9) `DELETE /api/events/{id}`
- **Access:** `ADMIN` only
- **Request Body:** None
- **Success (`204 No Content`):** Empty body.
- **Errors:**
  - `401`, `403`, `404` (`"Event not found"`)
  - `409`: `{"status": 409, "message": "Request conflicts with existing data", "requestId": "..."}` (when the event already has bookings)

---

### 4.3 Booking Endpoints (`/api/events/{id}/book`, `/api/bookings/...`)

#### 10) `POST /api/events/{id}/book`
- **Access:** Logged in (`USER` or `ADMIN`)
- **Request Body (`BookRequest`):**
  - `tickets`: required whole integer `>= 1`
  ```json
  {
    "tickets": 2
  }
  ```
- **Success (`201 Created` — `BookingResponse`):**
  ```json
  {
    "id": 10,
    "eventId": 1,
    "eventCode": "ROCK-2026",
    "eventName": "Rock Night",
    "tickets": 2,
    "totalPrice": 3000.00,
    "status": "CONFIRMED",
    "bookedAt": "2026-12-13T09:00:00Z",
    "cancelledAt": null
  }
  ```
- **Errors:**
  - `400`: `tickets < 1`, missing `tickets`, or fractional number (`1.5`)
  - `401`: unauthenticated
  - `404`: `"Event not found"`
  - `409`: `"Not enough seats available"` or `"Cannot book a past or started event"`

---

#### 11) `GET /api/bookings/me`
- **Access:** Logged in (`USER` or `ADMIN`)
- **Behavior:** Returns only the authenticated caller's bookings, ordered by `bookedAt DESC, id DESC`.
- **Success (`200 OK` — `BookingResponse[]`):**
  ```json
  [
    {
      "id": 10,
      "eventId": 1,
      "eventCode": "ROCK-2026",
      "eventName": "Rock Night",
      "tickets": 2,
      "totalPrice": 3000.00,
      "status": "CONFIRMED",
      "bookedAt": "2026-12-13T09:00:00Z",
      "cancelledAt": null
    }
  ]
  ```
- **Errors:** `401`

---

#### 12) `POST /api/bookings/{id}/cancel`
- **Access:** **Booking Owner only** (even an `ADMIN` who does not own the booking receives `403`).
- **Request Body:** None
- **Success (`200 OK` — `BookingResponse`):**
  ```json
  {
    "id": 10,
    "eventId": 1,
    "eventCode": "ROCK-2026",
    "eventName": "Rock Night",
    "tickets": 2,
    "totalPrice": 3000.00,
    "status": "CANCELLED",
    "bookedAt": "2026-12-13T09:00:00Z",
    "cancelledAt": "2026-12-13T09:15:00Z"
  }
  ```
- **Errors:**
  - `401`: unauthenticated
  - `403`: `"Access denied"` (caller is not the booking owner)
  - `404`: `"Booking not found"`
  - `409`: `"Booking is already cancelled"` or `"Cannot cancel a booking after the event has started"`

---

## 5. Frontend Architecture & Design Guide (M7)

### 5.1 Recommended Folder Structure (`frontend/`)

Follow the feature-based architecture from `docs/02-ARCHITECTURE.md`:

```text
frontend/
  index.html
  package.json
  vite.config.ts
  .env.example              # VITE_API_BASE_URL=http://localhost:8080
  src/
    api/
      client.ts             # fetch/axios wrapper: base URL, Bearer token, X-Request-Id, ApiError parsing, 401 handling
      auth.ts               # register, login, me
      events.ts             # listEvents, searchEvents, createEvent, updateEvent, addSeats, deleteEvent
      bookings.ts           # bookEvent, getMyBookings, cancelBooking
      types.ts              # TS interfaces & enums matching backend DTOs
    components/
      Navbar.tsx            # App header, role badge, navigation links (Events, My Bookings, Admin if ADMIN), Logout
      ProtectedRoute.tsx    # Redirects to /login if unauthenticated; optional requiredRole="ADMIN" guard
      ErrorBanner.tsx       # Displays ApiError.message (and subtle requestId reference)
      StatusBadge.tsx       # CONFIRMED / CANCELLED and category pills
    features/
      auth/
        AuthContext.tsx     # Stores token + user ({ id?, name?, email, role }), hydrates via /api/auth/me
        LoginPage.tsx       # /login
        RegisterPage.tsx    # /register
      events/
        EventsPage.tsx      # /events: search/filter bar + event cards/table + inline/modal booking form
        EventFilters.tsx    # name, venue, category, from, to, minPrice, maxPrice + Reset button
        BookTicketModal.tsx # Ticket count stepper/input (whole int >= 1, <= seatsAvailable), live total preview
      bookings/
        MyBookingsPage.tsx  # /bookings: booking history + Cancel action with confirmation/loading state
      admin/
        AdminEventsPage.tsx # /admin: event list + Create/Edit modal + Add Seats action + Delete with 409 handling
        EventForm.tsx       # Shared create/edit event form with client-side validation
    routes/
      AppRoutes.tsx
    App.tsx
    main.tsx
```

### 5.2 Pages, Routing & UI Rules

1. **Auth Pages (`/login`, `/register`):**
   - Registration validates `name` (non-empty, max 100), `email` (valid email), `password` (min 6 chars).
   - On `200`/`201`, store `token` + user profile (`name`, `email`, `role`) in `localStorage` and `AuthContext`, then navigate to `/events`.
   - On `401`/`409`/`400`, render the backend `ApiError.message` cleanly without clearing form inputs unexpectedly.
   - Calling `GET /api/auth/me` on app boot validates any persisted token; if it returns `401`, clear storage and show `/login`.

2. **Event Dashboard & Search (`/events`):**
   - Protected route (requires login).
   - Filter bar supports all 7 backend parameters (`name`, `venue`, `category`, `from`, `to`, `minPrice`, `maxPrice`). Omit empty query parameters when calling `GET /api/events/search` (or call `GET /api/events` when all filters are empty).
   - Client-side guard before sending search: if `from > to` or `minPrice > maxPrice`, show validation message.
   - Each event displays: `name`, `eventCode`, `venue`, `category` badge, formatted local date/time (`startsAt`), `price`, and `seatsAvailable`.
   - **Book button rule (required by spec):**
     - Disable the **Book** button when `event.seatsAvailable <= 0` (label e.g. `"Sold Out"`) **or** `new Date(event.startsAt).getTime() <= Date.now()` (label e.g. `"Started"`).
   - **Booking input rule:**
     - Enforce whole integers (`step="1"`, `min="1"`, `max={event.seatsAvailable}`, `Number.isInteger(tickets)`).
     - Show live estimated total (`tickets * event.price`), submit `POST /api/events/{id}/book`, refresh events/show success link to `/bookings`.

3. **My Bookings (`/bookings`):**
   - Protected route (requires login).
   - Fetches `GET /api/bookings/me`.
   - Displays `eventName`, `eventCode`, `tickets`, `totalPrice` (snapshotted price), `bookedAt`, `status` badge (`CONFIRMED` / `CANCELLED`), and `cancelledAt` if cancelled.
   - **Cancel button rule:**
     - Show/enable **Cancel** only when `booking.status === "CONFIRMED"`.
     - Disable button while request is in flight (prevent double-click).
     - On `200`, update row in place or refetch `GET /api/bookings/me`. On `409` (e.g. event already started), display `ApiError.message`.

4. **Admin Console (`/admin`):**
   - Protected + role-guarded (`user?.role === "ADMIN"`). Non-admins visiting `/admin` should be redirected to `/events` or shown an unauthorized message, and the Admin nav link should only appear for `ADMIN`.
   - **Create / Edit Event:** Uses `EventRequest` fields (`eventCode`, `name`, `venue`, `category` dropdown, local datetime converted to UTC ISO string for `startsAt`, `price >= 0`, whole integer `seatsAvailable >= 0`). Show `409` `"Event code already exists"` clearly.
   - **Add Seats:** Quick action per event (`POST /api/events/{id}/add-seats` with `{ seats }`, whole integer `>= 1`).
   - **Delete Event:** Confirmation before `DELETE /api/events/{id}`. If `409` is returned (because the event has existing bookings), display a clear message explaining that events with bookings cannot be deleted.

5. **Responsive Design & Visual Polish:**
   - Mobile-first Tailwind layout: collapsible/responsive navbar, stacked cards on mobile and clean grid/table views on desktop, clear focus states, loading skeletons/spinners, empty states ("No upcoming events match your filters", "You haven't booked any tickets yet"), and accessible labels (`htmlFor`, `aria-label`, `disabled` attributes).

### 5.3 API Client Error & Auth Handling Pattern

```ts
export class ApiRequestError extends Error {
  status: number;
  requestId?: string;

  constructor(status: number, message: string, requestId?: string) {
    super(message);
    this.status = status;
    this.requestId = requestId;
  }
}
```
- For `204 No Content` (e.g. `DELETE /api/events/{id}`), do **not** call `response.json()`.
- For non-2xx responses, parse JSON `{ status, message, requestId }` if present (fallback to `response.statusText`), throw `ApiRequestError`, and on `401` for non-auth endpoints trigger logout/redirect to `/login`.

### 5.4 M7 Frontend TDD Checklist (Vitest + React Testing Library)

Per `docs/06-EXECUTION_PLAN.md`, write failing tests first (Red → Green → Refactor):
1. **Auth forms:** Login & Register form validation, error message rendering on `401`/`409`, token persistence and redirect on success.
2. **Events & Book button:** Search filter query construction, **Book button disabled** when `seatsAvailable === 0` or `startsAt` is in the past, whole-number ticket validation, booking submission.
3. **My Bookings & Cancel:** Renders bookings with status badges, Cancel triggers `POST /api/bookings/{id}/cancel` and updates UI to `CANCELLED`, handles `409` errors.
4. **Admin routes & forms:** Redirects/blocks `USER` role from `/admin`, renders admin link only for `ADMIN`, Create/Edit/Add Seats/Delete flows including `409` delete conflict.
