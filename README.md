# Event Ticket Booking System

Full-stack TDD kata: register, log in, search events, book and cancel tickets, and manage events as Admin.

**Stack:** Java 21, Spring Boot, Spring Security, JPA/Hibernate, PostgreSQL, React, Tailwind.

## Documents
1. [Requirements](docs/01-REQUIREMENTS.md)
2. [Architecture](docs/02-ARCHITECTURE.md)
3. [Database schema](docs/03-DATABASE_SCHEMA.md)
4. [API](docs/04-API.md)
5. [TDD, SOLID and patterns](docs/05-TDD_AND_DESIGN.md)
6. [Execution plan](docs/06-EXECUTION_PLAN.md)
7. [Deployment](docs/07-DEPLOYMENT.md)
8. [AI rules](CLAUDE.md)

## Local setup
1. Copy `.env.example` to `.env` and fill in values (`DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`).
2. Start PostgreSQL with Docker:
   ```bash
   docker compose up -d
   ```
3. Run backend tests (uses Testcontainers PostgreSQL):
   ```bash
   cd backend
   ./mvnw test
   ```
4. Start the backend API:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```

## Screenshots
To be added in M9.

## Test report
To be added in M9.

## My AI Usage
To be written by me in M9:
- Tools used
- How I used them
- Reflection on how AI changed my workflow
