# car-expense-api
REST API for CarExpense – a comprehensive vehicle maintenance and fuel cost tracking platform. Built with Java 25, Spring Boot, PostgreSQL, Flyway, and OAuth2/JWT.

For local development, start PostgreSQL and run `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`.
The `dev` profile creates a default user for the vehicle endpoints. The current-user provider is temporary and
returns the same user for every request: this is not authentication and must not be used in production.
Swagger UI is available at `/swagger-ui.html`.

## Vehicle analytics

`GET /api/v1/vehicles/{vehicleId}/analytics/summary` returns `totalCost`, `categories` (amount and
percentage), `costPerKm`, `costPer100Km`, `averageConsumptionPer100Km` and `averagePricePerLiter`.
Fuel expenses are included once in the total. Costs per distance use the highest recorded expense odometer
minus the vehicle's initial odometer. Consumption uses total liters and distance across valid consecutive
full-to-full intervals, including partial fills between them; intervals with missing or non-increasing
odometer readings are excluded. Average fuel price is weighted by liters across all fuel entries. Ratios
are rounded to two decimal places and are `null` when their denominator is unavailable or zero.

`GET /api/v1/vehicles/{vehicleId}/analytics/monthly` returns twelve chronological `{month, amount}`
objects, including the current UTC month and zero amounts for months without expenses. Both endpoints
return 404 for a missing vehicle or one belonging to another user.
