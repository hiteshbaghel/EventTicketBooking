# Requirements: Event Ticket Booking System
IDs are used in tests and commits. FR/BR/UI/PR come from the assessment; EXT items are my additions.

## Stack
FastAPI, PostgreSQL (no in-memory DB), React, Tailwind, HTML5, CSS3.

## Functional (all except register and login need a token)
| ID | Requirement |
|---|---|
| FR-01 | POST /api/auth/register |
| FR-02 | POST /api/auth/login returns a JWT |
| FR-03 | POST /api/events: add event (admin) |
| FR-04 | GET /api/events: all upcoming events |
| FR-05 | GET /api/events/search by name |
| FR-06 | search by venue |
| FR-07 | search by category |
| FR-08 | search by date range |
| FR-09 | search by price range |
| FR-10 | PUT /api/events/{id} (admin) |
| FR-11 | DELETE /api/events/{id} (admin) |
| FR-12 | POST /api/events/{id}/book with {"tickets": 2} |
| FR-13 | POST /api/events/{id}/add-seats with {"seats": 50} (admin) |
| FR-14 | GET /api/bookings/me |
| FR-15 | POST /api/bookings/{id}/cancel |

Event fields: unique ID, event code, name, venue, category (concert, conference, sports,
theatre), date and time, ticket price, seats available.

## Business rules
| ID | Rule |
|---|---|
| BR-01 | Event code is unique on add and update, with a clear error |
| BR-02 | Tickets is a whole number >= 1 |
| BR-03 | Tickets cannot exceed seats available; sold out cannot be booked |
| BR-04 | A rejected booking never changes seats |
| BR-05 | An event that has started cannot be booked |
| BR-06 | Booking stores user, event, tickets, total (price at booking x tickets), time, status |
| BR-07 | Only the owner can cancel |
| BR-08 | Cancel only before the event starts |
| BR-09 | Cancel marks cancelled and returns the seats |
| BR-10 | A booking cannot be cancelled twice |

## UI
| ID | Requirement |
|---|---|
| UI-01 | Register and login forms |
| UI-02 | Dashboard of upcoming events |
| UI-03 | Search and filter |
| UI-04 | Book button with ticket count; disabled if sold out or started |
| UI-05 | My Bookings with Cancel where still possible |
| UI-06 | Admin add, update, delete, add seats |
| UI-07 | Responsive, appealing, good user experience |

## Process
- PR-01 Tests first, visible red-green-refactor commits; high, meaningful coverage
- PR-02 Clean, documented code; SOLID
- PR-03 AI co-author trailer on every AI-assisted commit
- PR-04 README: explanation, setup, screenshots, test report, "My AI Usage"
- PR-05 Complete unedited AI history in prompts/
- PR-06 New repository; first commit after the assessment was received
- PR-07 Submit a public repo or a git bundle
- Optional: live deployment

## Extensions (only after all items above pass)
- EXT-01 Mock payment (no real money): declined payment creates no booking and keeps seats; cancel marks refunded
- EXT-02 Request and business-event logs, no passwords or tokens
- EXT-03 CI/CD and AWS deployment on my domain
- EXT-04 CORS allow-list for local and production
- EXT-05 (optional) booking_opens_at: reject booking before this time; empty means open now
