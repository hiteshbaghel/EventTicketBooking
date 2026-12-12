# Requirements

## Roles
User and Admin. Registration always creates a User. Admin is seeded from environment variables.

## Functional
- Register and log in (JWT).
- Admin: add, update, delete events; add seats.
- User: list upcoming events; search by name, venue, category, date range, price range.
- User: book tickets, view own bookings, cancel own booking.

## Business rules
1. Event code is unique on create and update.
2. Tickets: whole number, at least 1, not more than seats available. On failure seats do not change.
3. A past or started event cannot be booked.
4. A booking stores user, event, tickets, total price at booking time, booking time, status (CONFIRMED or CANCELLED).
5. Only the owner can cancel, only before the event starts, only once. Seats are returned.

## Frontend
Register, login, event dashboard, search and filter, Book button (disabled if sold out or started), My Bookings with Cancel, Admin forms. Responsive.

## My additions (after core is complete, except logs)
- Mock payment module with tests.
- Structured logs and audit log.
- CI/CD for UI and backend; CORS for local and production.

## Submission
README with setup, screenshots, test report and "My AI Usage"; `prompts/` folder; clear TDD commit history; new repository.
