# car-expense-api
REST API for CarExpense – a comprehensive vehicle maintenance and fuel cost tracking platform. Built with Java 25, Spring Boot, PostgreSQL, Flyway, and OAuth2/JWT.

For local development, start PostgreSQL and run `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
The `dev` profile creates a default user for the vehicle endpoints. The current-user provider is temporary and
returns the same user for every request: this is not authentication and must not be used in production.
Swagger UI is available at `/swagger-ui.html`.
