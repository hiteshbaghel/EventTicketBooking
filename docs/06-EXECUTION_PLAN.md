# Execution plan

# Write Proper Comments and Push with Short Explanation to every Red and Green Buid and Test
git commit -m "feat: Implement user registration endpoint
Used an AI assistant to generate the initial boilerplate for the
controller and service, then manually added validation logic.

Co-authored-by: Antigravity <antigravity@users.noreply.github.com>"

| Module | Tests first (red) | Build (green) | Done when |
| --- | --- | --- | --- |
| M0 Setup | Context loads | Repo, apps, Docker Postgres, CI | CI green |
| M1 Auth | Register, duplicate email, login, protected route | User, BCrypt, JWT, roles, errors | Auth passes |
| M2 Events | CRUD, duplicate code, non-admin 403 | Entity, migration, service | Admin rules pass |
| M3 Search | Upcoming only, each and combined filters | Specifications | Filters pass |
| M4 Booking | Bad counts, past event, price snapshot, parallel requests | Reserve with lock | No overbooking |
| M5 Seats and cancel | Add seats, my bookings, owner, after start, twice | Services | All rules pass |
| M6 Logs | Request ID, audit row, no secrets | Filter, audit service | Logs readable |
| M7 Frontend | Forms, disabled button, cancel, admin routes | Pages one by one | Responsive |
| M8 Deploy | Smoke test | RDS, API, Vercel, CI/CD, CORS | Live URL works |
| M9 Submit | Full test run | README, screenshots, report, prompts | Checklist done |
| M10 Payments | Success, failure rollback, refund | PaymentGateway mock, V2 | All tests pass |

After M10, update screenshots and the test report.
