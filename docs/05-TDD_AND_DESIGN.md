# TDD, SOLID and patterns

## TDD cycle
1. Red: write one small test, see it fail for the right reason. Commit `test:`.
2. Green: least code to pass, all tests run. Commit `feat:`.
3. Refactor: clean while green. Commit `refactor:`.

## Tools
JUnit 5, Mockito, MockMvc, Testcontainers, JaCoCo; Vitest and React Testing Library.

## SOLID
- S: controller does HTTP, service does rules, repository does data.
- O: a new search filter is a new Specification.
- L: fakes behave like the real implementation.
- I: small interfaces (TokenIssuer, PaymentGateway).
- D: constructor injection of interfaces and a Clock.

## Patterns
Repository, Service layer, DTO/Mapper, Specification (search), domain methods (`event.reserve`, `booking.cancel`), Strategy (`PaymentGateway`), global exception handler.
