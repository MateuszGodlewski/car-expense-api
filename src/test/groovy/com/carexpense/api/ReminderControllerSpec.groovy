package com.carexpense.api

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class ReminderControllerSpec extends AbstractIntegrationSpec {
    private static final UUID OWNER = UUID.fromString('00000000-0000-0000-0000-000000000001')
    private static final UUID OTHER = UUID.fromString('00000000-0000-0000-0000-000000000002')
    private static final JsonMapper JSON = JsonMapper.builder().build()

    @LocalServerPort int port
    @Autowired JdbcTemplate jdbc
    HttpClient client = HttpClient.newHttpClient()
    UUID vehicle = UUID.randomUUID()
    UUID foreignVehicle = UUID.randomUUID()
    UUID foreignReminder = UUID.randomUUID()
    List<UUID> insertedUsers = []

    def setup() {
        [OWNER, OTHER].each { id ->
            if (jdbc.update('INSERT INTO users (id, external_id, email, display_name) VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING',
                    id, id.toString(), "${id}@reminder-spec.invalid".toString(), 'Test') == 1) insertedUsers << id
        }
        insertVehicle(vehicle, OWNER)
        insertVehicle(foreignVehicle, OTHER)
        jdbc.update('''INSERT INTO reminders (id, vehicle_id, title, type, due_odometer_km)
                       VALUES (?, ?, 'Foreign', 'SERVICE', 100)''', foreignReminder, foreignVehicle)
    }

    def cleanup() {
        [vehicle, foreignVehicle].each { jdbc.update('DELETE FROM vehicles WHERE id = ?', it) }
        insertedUsers.each { jdbc.update('DELETE FROM users WHERE id = ?', it) }
    }

    def 'creates, lists, completes and deletes a reminder'() {
        given:
        def payload = validReminder()

        when:
        def created = request('POST', "/api/v1/vehicles/${vehicle}/reminders", payload)

        then:
        created.statusCode() == 201

        when:
        def body = JSON.readValue(created.body(), Map)
        def id = UUID.fromString(body.id as String)

        then:
        body.vehicleId == vehicle.toString()
        body.title == payload.title
        body.type == payload.type
        body.dueDate == payload.dueDate
        body.dueOdometerKm == payload.dueOdometerKm
        body.notes == payload.notes
        !body.completed
        URI.create(created.headers().firstValue('Location').orElseThrow()).path == "/api/v1/reminders/${id}"

        when:
        def list = request('GET', "/api/v1/vehicles/${vehicle}/reminders")

        then:
        list.statusCode() == 200
        JSON.readValue(list.body(), List)*.id == [id.toString()]

        when:
        def completed = request('PATCH', "/api/v1/reminders/${id}/complete")

        then:
        completed.statusCode() == 200
        JSON.readValue(completed.body(), Map).with {
            it.id == id.toString() && it.status == 'COMPLETED' && it.completed
        }
        jdbc.queryForObject('SELECT is_completed FROM reminders WHERE id = ?', Boolean, id)

        when:
        def deleted = request('DELETE', "/api/v1/reminders/${id}")
        def afterDelete = request('GET', "/api/v1/vehicles/${vehicle}/reminders")

        then:
        deleted.statusCode() == 204
        afterDelete.statusCode() == 200
        JSON.readValue(afterDelete.body(), List).isEmpty()
        jdbc.queryForObject('SELECT count(*) FROM reminders WHERE id = ?', Long, id) == 0
    }

    def 'accepts either target independently including zero odometer: #description'() {
        when:
        def response = request('POST', "/api/v1/vehicles/${vehicle}/reminders", validReminder() + changes)

        then:
        response.statusCode() == 201
        def body = JSON.readValue(response.body(), Map)
        body.dueDate == changes.dueDate
        body.dueOdometerKm == changes.dueOdometerKm

        where:
        description     | changes
        'date only'     | [dueDate: '2035-01-01', dueOdometerKm: null]
        'odometer only' | [dueDate: null, dueOdometerKm: 0]
    }

    def 'updates all editable fields and preserves completion and identity'() {
        given:
        def created = request('POST', "/api/v1/vehicles/${vehicle}/reminders", validReminder())
        def original = JSON.readValue(created.body(), Map)
        def id = original.id
        request('PATCH', "/api/v1/reminders/${id}/complete")
        def replacement = [title: 'Updated', type: 'SERVICE', dueDate: null, dueOdometerKm: 0, notes: null]

        when:
        def updated = request('PUT', "/api/v1/reminders/${id}", replacement)
        def fetched = request('GET', "/api/v1/reminders/${id}")

        then:
        updated.statusCode() == 200
        fetched.statusCode() == 200
        def body = JSON.readValue(updated.body(), Map)
        body.id == id
        body.vehicleId == vehicle.toString()
        body.title == replacement.title
        body.type == replacement.type
        body.dueDate == null
        body.dueOdometerKm == 0
        body.notes == null
        body.completed
        body.status == 'COMPLETED'
        def persisted = JSON.readValue(fetched.body(), Map)
        [persisted.title, persisted.type, persisted.dueDate, persisted.dueOdometerKm, persisted.notes, persisted.completed, persisted.status] ==
                [body.title, body.type, body.dueDate, body.dueOdometerKm, body.notes, body.completed, body.status]
    }

    def 'rejects invalid updates without modifying the reminder: #description'() {
        given:
        def created = request('POST', "/api/v1/vehicles/${vehicle}/reminders", validReminder())
        def original = JSON.readValue(created.body(), Map)

        when:
        def response = request('PUT', "/api/v1/reminders/${original.id}", validReminder() + changes)

        then:
        response.statusCode() == 400
        def persisted = JSON.readValue(request('GET', "/api/v1/reminders/${original.id}").body(), Map)
        [persisted.title, persisted.type, persisted.dueDate, persisted.dueOdometerKm, persisted.notes, persisted.completed] ==
                [original.title, original.type, original.dueDate, original.dueOdometerKm, original.notes, original.completed]

        where:
        description         | changes
        'missing target'    | [dueDate: null, dueOdometerKm: null]
        'negative odometer' | [dueOdometerKm: -1]
        'blank title'       | [title: '   ']
        'long title'        | [title: 'x' * 151]
        'missing type'      | [type: null]
        'unknown type'      | [type: 'INVALID']
    }

    def 'rejects invalid reminder data without saving: #description'() {
        when:
        def response = request('POST', "/api/v1/vehicles/${vehicle}/reminders", validReminder() + changes)

        then:
        response.statusCode() == 400
        jdbc.queryForObject('SELECT count(*) FROM reminders WHERE vehicle_id = ?', Long, vehicle) == 0

        where:
        description          | changes
        'missing target'     | [dueDate: null, dueOdometerKm: null]
        'negative odometer'  | [dueOdometerKm: -1]
        'missing title'      | [title: null]
        'blank title'        | [title: '   ']
        'missing type'       | [type: null]
        'unknown type'       | [type: 'INVALID']
    }

    def 'foreign and missing vehicles cannot be listed or modified'() {
        given:
        def id = foreign ? foreignVehicle : UUID.randomUUID()

        expect:
        request('GET', "/api/v1/vehicles/${id}/reminders").statusCode() == 404
        request('POST', "/api/v1/vehicles/${id}/reminders", validReminder()).statusCode() == 404
        jdbc.queryForObject('SELECT count(*) FROM reminders WHERE vehicle_id = ?', Long, foreignVehicle) == 1

        where:
        foreign << [true, false]
    }

    def 'foreign and missing reminders cannot be read, updated, completed or deleted'() {
        given:
        def id = foreign ? foreignReminder : UUID.randomUUID()

        expect:
        request('GET', "/api/v1/reminders/${id}").statusCode() == 404
        request('PUT', "/api/v1/reminders/${id}", validReminder()).statusCode() == 404
        request('PATCH', "/api/v1/reminders/${id}/complete").statusCode() == 404
        request('DELETE', "/api/v1/reminders/${id}").statusCode() == 404
        !jdbc.queryForObject('SELECT is_completed FROM reminders WHERE id = ?', Boolean, foreignReminder)
        jdbc.queryForObject('SELECT title FROM reminders WHERE id = ?', String, foreignReminder) == 'Foreign'

        where:
        foreign << [true, false]
    }

    def 'OpenAPI describes reminder update and deletion'() {
        when:
        def response = request('GET', '/v3/api-docs')

        then:
        response.statusCode() == 200
        def api = JSON.readValue(response.body(), Map)
        def path = api.paths['/api/v1/reminders/{id}']
        path.put.requestBody.content['application/json'].schema.'$ref' == '#/components/schemas/UpdateReminderRequest'
        path.put.responses.keySet().containsAll(['200', '400', '404'])
        path.put.responses['200'].content.containsKey('application/json')
        path.delete.responses.keySet().containsAll(['204', '404'])
    }

    private void insertVehicle(UUID id, UUID owner) {
        jdbc.update('''INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type, currency, initial_odometer_km)
                       VALUES (?, ?, 'Test', 'Test', 2020, 'PETROL', 'PLN', 0)''', id, owner)
    }

    private static Map validReminder() {
        [title: 'Service', type: 'SERVICE', dueDate: '2035-01-01', dueOdometerKm: 10000, notes: 'Oil change']
    }

    private HttpResponse<String> request(String method, String path, Map payload = null) {
        def builder = HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
        if (payload != null) {
            builder.header('Content-Type', 'application/json')
                    .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload)))
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody())
        }
        client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }
}