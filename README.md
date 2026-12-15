# Car Expense API

A REST API for tracking vehicle ownership costs and maintenance.

## Features

- Manage vehicles and their expenses.
- Track fuel purchases and calculate fuel consumption.
- Record maintenance history and manage reminders.
- Explore total cost of ownership (TCO) and monthly analytics.

## Technology

- Java 25 and Spring Boot 4.2
- PostgreSQL 17 and Flyway
- Spring Security OAuth2 resource server and Keycloak
- Spock, Testcontainers and ArchUnit

## Architecture

The code is organized by feature, including `vehicle`, `expense`, `fuel`, `reminder`,
`analytics` and `user`. Feature API and domain packages separate HTTP contracts from business
logic, while `common` contains shared security and infrastructure. Requests use the authenticated
user identity to scope access to their data. Flyway manages the database schema.

## Local development

Requirements: Java 25, Docker with Compose, and a shell capable of running the Maven wrapper.

1. Copy `.env.example` to `.env` and replace every placeholder. The local values are for
   development only; never reuse them in a deployed environment.
2. Start the development services with `docker compose up -d`.
3. Set `SPRING_DATASOURCE_URL`, `DB_USERNAME`, and `DB_PASSWORD` in your shell to match the
   database settings in `.env`. The IDE-run application does not have database credential
   defaults and will fail to start unless these variables are supplied.
4. Run `./mvnw spring-boot:run` (on Windows, `./mvnw.cmd spring-boot:run`). Open
   [Swagger UI](http://localhost:8080/swagger-ui.html), select **Authorize**, and sign in
   with the test user.

Alternatively, `docker compose --profile full up -d --build` starts the API as well as
PostgreSQL and Keycloak. Compose's `.env` supplies interpolation values to Compose; it does not
automatically export them to an IDE or shell.

The supplied Compose and realm configuration is for local development only: it uses HTTP,
development credentials and Keycloak development mode. Use TLS, dedicated secrets and a
production identity provider configuration for deployment.

Keycloak is available at `http://localhost:8081` with realm `carexpense`, public client
`carexpense-web`, and the test user configured by `KEYCLOAK_TEST_USERNAME` and `KEYCLOAK_TEST_PASSWORD`.
The admin credentials are configured by `KC_BOOTSTRAP_ADMIN_USERNAME` and `KC_BOOTSTRAP_ADMIN_PASSWORD`.
These settings are for development only. The client permits redirects from
`http://localhost:4200`. A separate public client, `carexpense-swagger`, permits the Swagger OAuth2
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
origins separately when using another Angular origin.

## Production configuration

Provide these values through the deployment platform's secret and environment configuration:

- `SPRING_DATASOURCE_URL`, `DB_USERNAME`, and `DB_PASSWORD`
- `OAUTH2_ISSUER_URI` and `OAUTH2_JWK_SET_URI`
- `CORS_ALLOWED_ORIGINS`
- `SWAGGER_OAUTH_CLIENT_ID`

The application intentionally has no database credential defaults. Use TLS for PostgreSQL and
the identity provider, use a dedicated production realm/client, and rotate all secrets. Do not use
the development Keycloak realm, bootstrap administrator account, test user, or HTTP endpoints in
production. Configure the production frontend origin in `CORS_ALLOWED_ORIGINS`, and configure the
same origin as the Keycloak web origin and redirect URI for `carexpense-web`.

## Running tests

Run `./mvnw test` (or `./mvnw.cmd test` on Windows). Integration tests require a running
Docker daemon for Testcontainers. Run `./mvnw verify` for the complete verification lifecycle.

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
