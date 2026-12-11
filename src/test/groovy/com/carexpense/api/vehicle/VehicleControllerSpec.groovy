package com.carexpense.api.vehicle

import com.carexpense.api.AbstractIntegrationSpec
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class VehicleControllerSpec extends AbstractIntegrationSpec {

    private static final UUID OWNER = UUID.fromString('00000000-0000-0000-0000-000000000001')
    private static final UUID OTHER_OWNER = UUID.fromString('00000000-0000-0000-0000-000000000002')
    private static final JsonMapper JSON = JsonMapper.builder().build()

    @LocalServerPort
    int port

    @Autowired
    JdbcTemplate jdbc

    HttpClient client = HttpClient.newHttpClient()
    UUID ownVehicle = UUID.randomUUID()
    UUID otherVehicle = UUID.randomUUID()
    UUID createdVehicle
    List<UUID> insertedUsers = []

    def setup() {
        [OWNER, OTHER_OWNER].each { id ->
            if (jdbc.update('''INSERT INTO users (id, external_id, email, display_name)
                               VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING''',
                    id, id.toString(), "${id}@vehicle-spec.invalid".toString(), 'Vehicle test') == 1) {
                insertedUsers << id
            }
        }
        insertVehicle(ownVehicle, OWNER, 'Own')
        insertVehicle(otherVehicle, OTHER_OWNER, 'Other')
    }

    def cleanup() {
        [createdVehicle, ownVehicle, otherVehicle].findAll().each { id ->
            jdbc.update('DELETE FROM vehicles WHERE id = ?', id)
        }
        insertedUsers.each { id -> jdbc.update('DELETE FROM users WHERE id = ?', id) }
    }

    def 'POST creates a vehicle for the authenticated owner and returns its location and representation'() {
        given:
        def payload = validVehicle() + [ownerId: OTHER_OWNER.toString()]

        when:
        def response = post(payload)

        then:
        response.statusCode() == 201

        when:
        def body = JSON.readValue(response.body(), Map)
        if (body.id) createdVehicle = UUID.fromString(body.id as String)

        then:
        createdVehicle != null
        URI.create(response.headers().firstValue('Location').orElseThrow()).path == "/api/v1/vehicles/${createdVehicle}"
        body.make == payload.make
        body.model == payload.model
        body.productionYear == payload.productionYear
        body.licensePlate == payload.licensePlate
        body.fuelType == payload.fuelType
        body.currency == payload.currency
        body.initialOdometerKm == payload.initialOdometerKm

        and:
        def row = jdbc.queryForMap('SELECT * FROM vehicles WHERE id = ?', createdVehicle)
        row.owner_id == OWNER
        row.make == payload.make
        row.model == payload.model
        row.production_year == payload.productionYear
        row.license_plate == payload.licensePlate
        row.fuel_type == payload.fuelType
        row.currency == payload.currency
        row.initial_odometer_km == payload.initialOdometerKm
        row.created_at != null
        row.updated_at != null

        when:
        def getResponse = get("/api/v1/vehicles/${createdVehicle}")

        then:
        getResponse.statusCode() == 200

        when:
        def retrieved = JSON.readValue(getResponse.body(), Map)

        then:
        retrieved.id == createdVehicle.toString()
        retrieved.make == payload.make
        retrieved.productionYear == payload.productionYear
    }

    def 'GET lists only the authenticated owner vehicles and retrieves an owned vehicle'() {
        when:
        def response = get('/api/v1/vehicles')

        then:
        response.statusCode() == 200

        when:
        def vehicles = JSON.readValue(response.body(), List)

        then:
        vehicles*.id.contains(ownVehicle.toString())
        !vehicles*.id.contains(otherVehicle.toString())
        vehicles.every { vehicle ->
            jdbc.queryForObject('SELECT owner_id FROM vehicles WHERE id = ?', UUID,
                    UUID.fromString(vehicle.id as String)) == OWNER
        }

        when:
        def detail = get("/api/v1/vehicles/${ownVehicle}")

        then:
        detail.statusCode() == 200

        when:
        def body = JSON.readValue(detail.body(), Map)

        then:
        body.id == ownVehicle.toString()
        body.make == 'Own'
    }

    def 'new subject with an existing email retains access to the existing owner vehicles'() {
        given:
        def newSubject = UUID.randomUUID().toString()
        def email = "${OWNER}@vehicle-spec.invalid".toString()

        when:
        def response = client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles/${ownVehicle}"))
                .header('Authorization', "Bearer ${token(newSubject, email, 'Updated Name')}".toString())
                .GET().build(), HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 200
        JSON.readValue(response.body(), Map).id == ownVehicle.toString()
        def user = jdbc.queryForMap('SELECT id, external_id, display_name FROM users WHERE email = ?', email)
        user.id == OWNER
        user.external_id == newSubject
        user.display_name == 'Updated Name'
        jdbc.queryForObject('SELECT owner_id FROM vehicles WHERE id = ?', UUID, ownVehicle) == OWNER
    }

    def 'GET returns 404 for an unknown vehicle and another owner vehicle'() {
        when:
        def response = get("/api/v1/vehicles/${foreign ? otherVehicle : UUID.randomUUID()}")

        then:
        response.statusCode() == 404
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/problem+json')
        JSON.readValue(response.body(), Map).status == 404

        where:
        foreign << [false, true]
    }

    def 'POST rejects invalid vehicle data without writing to PostgreSQL: #description'() {
        given:
        def before = jdbc.queryForObject('SELECT count(*) FROM vehicles', Long)

        when:
        def response = post(validVehicle() + changes)

        then:
        response.statusCode() == 400
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/problem+json')
        JSON.readValue(response.body(), Map).status == 400
        jdbc.queryForObject('SELECT count(*) FROM vehicles', Long) == before

        where:
        description          | changes
        'missing make'       | [make: null]
        'blank model'        | [model: '']
        'year below range'   | [productionYear: 1899]
        'year above range'   | [productionYear: 2101]
        'negative odometer'  | [initialOdometerKm: -1]
        'unknown fuel type'  | [fuelType: 'INVALID']
        'missing fuel type'  | [fuelType: null]
        'currency too long'  | [currency: 'PLNN']
    }

    private void insertVehicle(UUID id, UUID owner, String make) {
        jdbc.update('''INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type, currency, initial_odometer_km)
                       VALUES (?, ?, ?, ?, ?, ?, ?, ?)''', id, owner, make, 'Test', 2020, 'PETROL', 'PLN', 100)
    }

    private static Map validVehicle() {
        [make: 'Toyota', model: 'Corolla', productionYear: 2020, licensePlate: 'WA12345',
         fuelType: 'PETROL', currency: 'PLN', initialOdometerKm: 12345]
    }

    private HttpResponse<String> get(String path) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
                .GET().build(), HttpResponse.BodyHandlers.ofString())
    }

    private HttpResponse<String> post(Map payload) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
                .header('Content-Type', 'application/json')
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload)))
                .build(), HttpResponse.BodyHandlers.ofString())
    }
}