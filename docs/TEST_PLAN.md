# Test Plan

## Levels
- **Unit** (most): services with fake repositories and a fixed clock.
- **Integration**: API + real PostgreSQL (status codes, auth, constraints, concurrency).
- **Frontend**: components with React Testing Library and MSW.

Target: 90%+ coverage on services, 80%+ overall. Run `pytest --cov=app --cov-report=term-missing`.

## Cases (write each one failing first)
**Auth**
- [ ] register succeeds and password is hashed
- [ ] duplicate email (any case) is rejected
- [ ] `role` sent in register is not applied
- [ ] login returns token; wrong password or unknown email gives the same 401
- [ ] missing, invalid or expired token gives 401; normal user on admin route gives 403

**Events**
- [ ] admin creates event; all fields validated
- [ ] duplicate event code rejected on create and on update
- [ ] update keeping its own code succeeds
- [ ] list returns only upcoming events, soonest first
- [ ] search by each filter, and combined; reversed date or price range gives 422
- [ ] delete without bookings succeeds; with bookings gives 409

**Booking**
- [ ] success reduces seats and stores user, event, tickets, total, time, status
- [ ] 0, -1, 1.5, "2", true rejected; seats unchanged
- [ ] more than available rejected; exactly the remaining number succeeds
- [ ] started event (including starts_at == now) rejected
- [ ] later price change does not change an old total
- [ ] two parallel requests for the last seat: exactly one succeeds

**Add seats**
- [ ] admin adds seats; invalid number rejected; unknown event 404

**My bookings and cancel**
- [ ] user sees only own bookings
- [ ] cancel marks cancelled and returns seats
- [ ] other user (including an admin) gets 403
- [ ] cancel after event start rejected
- [ ] second cancel rejected and seats returned only once

**Frontend**
- [ ] login and register show server errors
- [ ] Book is disabled when sold out or started
- [ ] booking sends the chosen number and refreshes seats
- [ ] Cancel appears only when `can_cancel` is true
- [ ] admin controls are hidden from normal users
