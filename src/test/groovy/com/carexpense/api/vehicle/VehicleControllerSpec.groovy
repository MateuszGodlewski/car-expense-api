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
        given:
        def id = foreign ? otherVehicle : UUID.randomUUID()

        when:
        def response = get("/api/v1/vehicles/${id}")

        then:
        response.statusCode() == 404
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/json')
        def error = JSON.readValue(response.body(), Map)
        error.status == 404
        error.error == 'Not Found'
        error.code == 'NOT_FOUND'
        error.message == 'Resource not found.'
        error.path == "/api/v1/vehicles/${id}"
        error.fieldErrors.empty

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
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/json')
        def error = JSON.readValue(response.body(), Map)
        error.status == 400
        error.code == 'VALIDATION_FAILED'
        error.message == 'Request validation failed.'
        error.path == '/api/v1/vehicles'
        error.fieldErrors
        error.fieldErrors.every { it.field && it.message }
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

    def 'PUT replaces vehicle details without changing ownership'() {
        given:
        def payload = validVehicle() + [licensePlate: null, ownerId: OTHER_OWNER.toString()]
        def before = jdbc.queryForMap('SELECT created_at, owner_id FROM vehicles WHERE id = ?', ownVehicle)

        when:
        def response = put(ownVehicle, payload)

        then:
        response.statusCode() == 200
        def body = JSON.readValue(response.body(), Map)
        body.id == ownVehicle.toString()
        body.make == payload.make
        body.model == payload.model
        body.productionYear == payload.productionYear
        body.licensePlate == null
        body.fuelType == payload.fuelType
        body.currency == payload.currency
        body.initialOdometerKm == payload.initialOdometerKm
        def row = jdbc.queryForMap('SELECT * FROM vehicles WHERE id = ?', ownVehicle)
        row.owner_id == before.owner_id
        row.created_at == before.created_at
        row.make == payload.make
        row.model == payload.model
        row.production_year == payload.productionYear
        row.license_plate == null
        row.fuel_type == payload.fuelType
        row.currency == payload.currency
        row.initial_odometer_km == payload.initialOdometerKm
        JSON.readValue(get("/api/v1/vehicles/${ownVehicle}").body(), Map).make == payload.make
    }

    def 'PUT rejects invalid data without changing the vehicle'() {
        when:
        def response = put(ownVehicle, validVehicle() + changes)

        then:
        response.statusCode() == 400
        jdbc.queryForObject('SELECT make FROM vehicles WHERE id = ?', String, ownVehicle) == 'Own'

        where:
        changes << [[make: ''], [productionYear: null], [initialOdometerKm: -1], [fuelType: 'INVALID'], [currency: 'PLNN']]
    }

    def '#method returns 404 for missing or foreign vehicles without changing the foreign vehicle'() {
        given:
        def id = foreign ? otherVehicle : UUID.randomUUID()

        when:
        def response = method == 'PUT' ? put(id, validVehicle()) : delete(id)

        then:
        response.statusCode() == 404
        jdbc.queryForObject('SELECT make FROM vehicles WHERE id = ?', String, otherVehicle) == 'Other'

        where:
        method   | foreign
        'PUT'    | false
        'PUT'    | true
        'DELETE' | false
        'DELETE' | true
    }

    def 'DELETE removes an owned vehicle and returns no content'() {
        when:
        def response = delete(ownVehicle)

        then:
        response.statusCode() == 204
        response.body().isEmpty()
        jdbc.queryForObject('SELECT count(*) FROM vehicles WHERE id = ?', Long, ownVehicle) == 0
        get("/api/v1/vehicles/${ownVehicle}").statusCode() == 404
        jdbc.queryForObject('SELECT count(*) FROM vehicles WHERE id = ?', Long, otherVehicle) == 1
    }

    def 'OpenAPI describes vehicle update and deletion'() {
        when:
        def response = get('/v3/api-docs')

        then:
        response.statusCode() == 200
        def operations = JSON.readValue(response.body(), Map).paths['/api/v1/vehicles/{id}']
        operations.put.requestBody != null
        operations.put.requestBody.content['application/json'].schema['$ref'] == '#/components/schemas/UpdateVehicleRequest'
        operations.put.responses['200'].content.containsKey('application/json')
        operations.put.responses.keySet().containsAll(['200', '400', '404'])
        operations.delete.responses.keySet().containsAll(['204', '404'])
    }

    private HttpResponse<String> put(UUID id, Map payload) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles/${id}"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
                .header('Content-Type', 'application/json')
                .PUT(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload)))
                .build(), HttpResponse.BodyHandlers.ofString())
    }

    private HttpResponse<String> delete(UUID id) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles/${id}"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
                .DELETE().build(), HttpResponse.BodyHandlers.ofString())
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