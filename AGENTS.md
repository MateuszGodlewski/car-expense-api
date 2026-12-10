# Project Context & AI Agent Guidelines (`car-expense-api`)

## Tech Stack
- **Language:** Java 25 (use modern features: `record` for DTOs, pattern matching, `var` where clear).
- **Framework:** Spring Boot 3.5+ (Web, Data JPA, Validation, Actuator).
- **Database:** PostgreSQL 17 with **Flyway** for schema migrations (`ddl-auto: validate`).
- **Testing:** **Spock Framework** (Groovy) + **Testcontainers** (PostgreSQL).
- **Build Tool:** Maven (`./mvnw`).

## Coding Conventions & Architecture
- **No Lombok:** Do NOT use Lombok annotations (`@Data`, `@Slf4j`, etc.). Use Java `record` for DTOs/requests/responses, standard constructors for Spring bean injection, and SLF4J `LoggerFactory` for logging.
- **Database Migrations:** Never modify existing Flyway migration files (`V1__...`). Always create a new versioned SQL script (`V2__...`, `V3__...`) in `src/main/resources/db/migration`.
- **Financial Data:** Always use `BigDecimal` for monetary amounts and fuel prices. Map monetary amounts to `NUMERIC(10, 2)` and fuel prices to `NUMERIC(8, 3)` in SQL. Never use `double` or `float` for money.
- **Validation:** Use Jakarta Bean Validation annotations (`@NotNull`, `@Positive`, `@PastOrPresent`) on request DTO records and `@Valid` in controllers.
- **REST API:** Follow RESTful naming conventions. Return `ResponseEntity` with appropriate HTTP status codes (`201 Created`, `204 No Content`, etc.).
- **Architecture:** Package-by-Feature modular structure (`com.carexpense.api.<feature>.api` and `com.carexpense.api.<feature>.domain`).

## Testing Rules
- **Spock Only:** Write ALL unit and integration tests using **Spock Framework** (Groovy classes extending `spock.lang.Specification`) placed in `src/test/groovy` with the `*Spec.groovy` suffix.
- **No JUnit / Mockito:** Do NOT write tests in JUnit 5 (`@Test` from `org.junit.jupiter`) and do NOT use Mockito (`@MockBean`, `Mockito.when`). Use Spock's native BDD blocks (`given:`, `when:`, `then:`, `where:`) and Spock's built-in mocking (`Mock()`, `Stub()`).
- **Integration Tests:** Use `@SpringBootTest` alongside Testcontainers (`PostgreSQLContainer`) for repository and full-stack API tests.

## Git & Workflow
- Follow Conventional Commits (`feat:`, `fix:`, `chore:`, `test:`, `docs:`, `refactor:`).
- Always verify changes by running `./mvnw test` before finishing a task.
