# TDD Guide: follow in order

## The loop (every row below)
1. RED: write one test. Run it. Check it fails for the expected reason. Commit `test: ...`
2. GREEN: write the least code that passes. Run all tests. Commit `feat: ...` (or `fix:`)
3. REFACTOR: remove duplication, improve names. Tests stay green. Commit `refactor: ...` only if something changed.

Rules: no production code without a failing test. Config and tool setup are `chore:` commits.
If a new test passes immediately, commit it as `test:` and do not fake a failure.

## Module 1: Foundation
| # | RED (test) | GREEN (code) | REFACTOR |
|---|---|---|---|
| 1.1 | GET /health returns ok | app and route | - |
| 1.2 | settings read DATABASE_URL and JWT_SECRET from env | `core/config.py` | one settings provider |
| 1.3 | a saved user can be read back | session, User model, migration | shared DB fixture |
| 1.4 | allowed origin gets CORS header, unknown origin does not | CORSMiddleware from CORS_ORIGINS | settings parser |
| 1.5 | each request is logged with id and status, no secrets | logging middleware | logging setup module |

## Module 2: Auth
| # | RED | GREEN | REFACTOR |
|---|---|---|---|
| 2.1 | register returns a user, password hashed (fake repo) | AuthService.register | repository interface, hasher |
| 2.2 | duplicate email in any case rejected | lowercase and check | domain exception |
| 2.3 | POST /register returns 201; duplicate 409; role ignored | router, schema | central error handler |
| 2.4 | login returns token; bad credentials 401 | login, JWT | token service |
| 2.5 | expired or invalid token 401 | get_current_user | move to `deps.py` |
| 2.6 | normal user gets 403 on admin dependency | require_admin | - |
| 2.7 | seed script creates one admin, safe to run twice | seed_admin | - |

## Module 3: Events
| # | RED | GREEN | REFACTOR |
|---|---|---|---|
| 3.1 | admin creates an event | model, migration, service, route | EventRepository |
| 3.2 | invalid fields rejected | schema validation | shared types |
| 3.3 | duplicate code rejected on create | unique constraint, 409 | exception mapping |
| 3.4 | list shows only upcoming, soonest first | list_upcoming with Clock | fixed-clock fixture |
| 3.5 | update works; another event's code rejected | update | reuse validation |
| 3.6 | delete works; unknown id 404 | delete | common lookup |

## Module 4: Search
One cycle each: name, venue, category, date range, price range, combined filters,
reversed range gives 422. Refactor into `EventFilter` after the second filter.

## Module 5: Booking
| # | RED | GREEN | REFACTOR |
|---|---|---|---|
| 5.1 | booking reduces seats and stores the record | BookingService.book | Unit of Work |
| 5.2 | more than available rejected, seats unchanged | seat check | domain exception |
| 5.3 | started event rejected, including starts_at == now | clock check | policy method |
| 5.4 | 0, -1, 1.5, "2", true rejected | StrictInt, ge=1 | - |
| 5.5 | price change keeps old total | store unit_price | - |
| 5.6 | parallel requests for last seat: one wins (PostgreSQL) | atomic UPDATE (`fix:`) | move into repository |
| 5.7 | booking blocks event delete with 409 | check bookings | - |

For 5.6, make both requests read before either writes (for example with a barrier
in a test repository), so the failure is repeatable.

## Module 6: Seats, my bookings, cancel
One cycle each: add seats; invalid seats; user sees only own bookings; cancel returns seats;
non-owner 403; after start 409; second cancel 409; parallel cancel returns seats once.

## Module 7-9: Frontend (Vitest, React Testing Library, MSW)
| # | RED | GREEN |
|---|---|---|
| 7.1 | login form submits and stores token | LoginForm, AuthContext |
| 7.2 | register form shows server error | RegisterForm |
| 7.3 | guest is redirected to login | ProtectedRoute |
| 8.1 | events are listed | EventList |
| 8.2 | filters send correct query | SearchBar |
| 8.3 | Book disabled when sold out or started | EventCard |
| 8.4 | chosen ticket count is sent, seats refresh | BookDialog |
| 9.1 | Cancel shown only when allowed | MyBookings |
| 9.2 | admin controls hidden from users | role check |
| 9.3 | admin add, edit, delete, add seats (one cycle each) | admin forms |

Refactor after each: extract the API client and hooks. Styling changes are `style:` commits.

## Module 10: Payments (after modules 1-9 pass)
| # | RED | GREEN | REFACTOR |
|---|---|---|---|
| 10.1 | successful booking records a paid payment | gateway interface, mock, table | inject gateway |
| 10.2 | declined payment: 402, no booking, seats unchanged | rollback | domain exception |
| 10.3 | cancel marks payment refunded, only once | refund | - |
| 10.4 | (optional EXT-05) booking before opening time rejected | booking_opens_at | booking policy |

## Module 11: Deployment and CI/CD
Configuration only: `chore:` / `ci:` commits. Follow DEPLOYMENT.md. Add ci.yml once
backend and frontend both have a first test.

## Before each push
`pytest --cov=app` and `npm test` are green, and `prompts/` is up to date.

## Working efficiently
- One session per module. Start with: "Follow CLAUDE.md. Start step X.Y RED."
- One step per prompt. Paste only the relevant error lines or test summary.
- Do not paste whole files again if the tool can already read them.
- Ask all doubts about a step in one message.

## Prompt history (required for submission)
- Save every session's full, unedited prompts and answers in `prompts/` as .txt.
- Claude Code: run `/export prompts/NN-module.txt` before ending or clearing a session.
- Web chat: copy the whole conversation into a .txt file, or add its public share link.
- Never summarise, shorten or rewrite. Only redact credentials, personal info and local paths.
