# car-expense-api
REST API for CarExpense – a comprehensive vehicle maintenance and fuel cost tracking platform. Built with Java 25, Spring Boot, PostgreSQL, Flyway, and OAuth2/JWT.

For local development, copy `.env.example` to `.env` and set your PostgreSQL and Keycloak credentials.
Then run `docker compose up -d` and `./mvnw spring-boot:run`. Set `DB_USERNAME` and `DB_PASSWORD`
for the application to match `POSTGRES_USER` and `POSTGRES_PASSWORD` in `.env`.
Keycloak is available at `http://localhost:8081` with realm `carexpense`, public client
`carexpense-web`, and the test user configured by `KEYCLOAK_TEST_USERNAME` and `KEYCLOAK_TEST_PASSWORD`.
The admin credentials are configured by `KC_BOOTSTRAP_ADMIN_USERNAME` and `KC_BOOTSTRAP_ADMIN_PASSWORD`.
These settings are for development only. The client permits redirects from
`http://localhost:3000`. A separate public client, `carexpense-swagger`, permits the Swagger OAuth2
redirect from `http://localhost:8080/swagger-ui/oauth2-redirect.html` using PKCE. Keycloak data is
ephemeral and re-imported on container creation; existing realms must be updated or re-imported.

API requests to `/api/v1/**` require an `Authorization: Bearer <access_token>` header. For local testing,
obtain an access token using the password grant (the web client should use authorization code with PKCE).
After loading the values from `.env` into your shell, run:

```sh
curl -X POST http://localhost:8081/realms/carexpense/protocol/openid-connect/token \
  -d 'client_id=carexpense-web' -d 'grant_type=password' \
  --data-urlencode "username=$KEYCLOAK_TEST_USERNAME" --data-urlencode "password=$KEYCLOAK_TEST_PASSWORD" \
  -d 'scope=openid profile email'
```

The issuer and JWKS URLs can be configured through `OAUTH2_ISSUER_URI` and `OAUTH2_JWK_SET_URI`.
Tokens must contain `sub`, `email` and `name`; the corresponding user is created or updated on demand.
Existing development users are not automatically linked to a Keycloak identity. Swagger UI is available at
`/swagger-ui.html`; the API documentation and health endpoint are public.

Swagger UI's **Authorize** button uses the Keycloak authorization-code flow with PKCE. Keep the
`openid`, `profile`, and `email` scopes selected to obtain the identity claims required by the API. Configure
the public client with `SWAGGER_OAUTH_CLIENT_ID` if needed; its redirect URI and web origin must
match the backend's browser-facing URL in Keycloak. The OpenAPI contract is available at
`/v3/api-docs` (JSON) and `/v3/api-docs.yaml` (YAML).

Browser requests to `/api/v1/**` are allowed from `http://localhost:4200` by default. Set
`CORS_ALLOWED_ORIGINS` to a comma-separated list of exact origins for other environments; CORS
does not replace bearer-token authentication. Configure Keycloak's client redirect URIs and web
origins separately for any Angular application.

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
