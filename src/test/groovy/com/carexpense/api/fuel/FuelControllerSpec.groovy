package com.carexpense.api.fuel

import com.carexpense.api.AbstractIntegrationSpec
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class FuelControllerSpec extends AbstractIntegrationSpec {
    private static final JsonMapper JSON = JsonMapper.builder().build()
    @LocalServerPort int port
    @Autowired JdbcTemplate jdbc
    HttpClient client = HttpClient.newHttpClient()
    UUID owner = UUID.randomUUID()
    UUID other = UUID.randomUUID()
    UUID vehicle = UUID.randomUUID()

    def setup() {
        [owner, other].each { id ->
            jdbc.update('INSERT INTO users (id, external_id, email, display_name) VALUES (?, ?, ?, ?)',
                    id, id.toString(), "${id}@fuel-spec.invalid".toString(), 'Fuel test')
        }
        jdbc.update('''INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type)
                       VALUES (?, ?, ?, ?, ?, ?)''', vehicle, owner, 'Test', 'Car', 2020, 'PETROL')
    }

    def cleanup() {
        jdbc.update('DELETE FROM vehicles WHERE id = ?', vehicle)
        jdbc.update('DELETE FROM users WHERE id IN (?, ?)', owner, other)
    }

    def 'updating and deleting fuel entries recalculates subsequent history'() {
        given:
        def first = create(fuel(10000, 50, true))
        def partial = create(fuel(10200, 10, false))
        def last = create(fuel(10500, 40, true))

        expect:
        history()[2].consumptionPer100Km == 10.0

        when:
        def updated = request('PUT', "/fuel-entries/${partial}", fuel(10200, 20, false))

        then:
        updated.statusCode() == 204
        history()[2].consumptionPer100Km == 12.0

        when:
        def deleted = request('DELETE', "/fuel-entries/${partial}")

        then:
        deleted.statusCode() == 204
        history()*.expenseId == [first, last]
        history()[1].consumptionPer100Km == 8.0
    }

    def 'deleting a fuel expense through the expense endpoint recalculates history'() {
        given:
        create(fuel(10000, 50, true))
        def partial = create(fuel(10200, 10, false))
        create(fuel(10500, 40, true))

        when:
        def deleted = request('DELETE', "/expenses/${partial}")

        then:
        deleted.statusCode() == 204
        history().size() == 2
        history()[1].consumptionPer100Km == 8.0
    }

    def 'invalid and unauthorized mutations leave fuel history unchanged'() {
        given:
        def id = create(fuel(10000, 50, true))

        expect:
        request('PUT', "/fuel-entries/${id}", fuel(10000, 0, true)).statusCode() == 400
        request('PUT', "/fuel-entries/${id}", fuel(10000, 30, true), other).statusCode() == 404
        request('DELETE', "/fuel-entries/${id}", null, other).statusCode() == 404
        request('DELETE', "/fuel-entries/${UUID.randomUUID()}").statusCode() == 404
        history().size() == 1
        history()[0].liters == 50
    }

    def 'top-level fuel endpoints update and delete with calculated amount and history'() {
        given:
        create(fuel(10000, 50, true))
        def partial = create(fuel(10200, 10, false))
        create(fuel(10500, 40, true))
        def body = [expenseDate: '2025-01-01', odometerKm: 10200, liters: 20.005,
                    pricePerLiter: 2.001, isFullTank: false, stationName: 'Station', notes: 'Updated']

        when:
        def response = topRequest('PUT', partial, body)
        def result = JSON.readValue(response.body(), Map)

        then:
        response.statusCode() == 200
        result.id == partial
        result.vehicleId == vehicle.toString()
        result.expenseDate == '2025-01-01'
        result.amount == 40.03
        result.odometerKm == 10200
        result.liters == 20.005
        result.pricePerLiter == 2.001
        result.isFullTank == false
        result.stationName == 'Station'
        result.notes == 'Updated'
        jdbc.queryForObject('SELECT amount FROM expenses WHERE id = ?', BigDecimal, UUID.fromString(partial)) == 40.03
        jdbc.queryForObject('SELECT title FROM expenses WHERE id = ?', String, UUID.fromString(partial)) == 'Tank'
        history()[2].consumptionPer100Km == 12.0

        when:
        def deleted = topRequest('DELETE', partial)

        then:
        deleted.statusCode() == 204
        history().size() == 2
        history()[1].consumptionPer100Km == 8.0
        jdbc.queryForObject('SELECT count(*) FROM fuel_entries WHERE expense_id = ?', Integer, UUID.fromString(partial)) == 0
    }

    def 'top-level fuel mutations reject invalid, unknown, non-fuel and unowned entries'() {
        given:
        def id = create(fuel(10000, 50, true))
        def nonFuel = UUID.randomUUID()
        jdbc.update('''INSERT INTO expenses (id, vehicle_id, category, expense_date, amount, title)
                       VALUES (?, ?, ?, ?, ?, ?)''', nonFuel, vehicle, 'OTHER', java.sql.Date.valueOf('2025-01-01'), 10, 'Other')
        def body = [expenseDate: '2025-01-01', odometerKm: 10000, liters: 10,
                    pricePerLiter: 2, isFullTank: true]

        expect:
        topRequest('PUT', id, body + [liters: 0]).statusCode() == 400
        topRequest('PUT', id, body + [isFullTank: null]).statusCode() == 400
        topRequest('PUT', id, body + [liters: 0.001, pricePerLiter: 0.001]).statusCode() == 400
        topRequest('PUT', id, body + [liters: 99999, pricePerLiter: 99999]).statusCode() == 400
        topRequest('PUT', id, body, other).statusCode() == 404
        topRequest('DELETE', id, null, other).statusCode() == 404
        topRequest('PUT', UUID.randomUUID().toString(), body).statusCode() == 404
        topRequest('DELETE', UUID.randomUUID().toString()).statusCode() == 404
        topRequest('PUT', nonFuel.toString(), body).statusCode() == 404
        topRequest('DELETE', nonFuel.toString()).statusCode() == 404
        history().size() == 1
        history()[0].liters == 50
    }

    private String create(Map body) {
        def response = request('POST', '/fuel-entries', body)
        assert response.statusCode() == 201
        JSON.readValue(response.body(), Map).expenseId
    }

    private List history() {
        def response = request('GET', '/fuel-entries')
        assert response.statusCode() == 200
        JSON.readValue(response.body(), List)
    }

    private static Map fuel(int odometer, int liters, boolean full) {
        [date: '2025-01-01', amount: liters * 2, odometerKm: odometer, title: 'Tank',
         liters: liters, pricePerLiter: 2, fullTank: full]
    }

    private HttpResponse<String> request(String method, String path, Map body = null, UUID subject = owner) {
        send(method, "/api/v1/vehicles/${vehicle}${path}", body, subject)
    }

    private HttpResponse<String> topRequest(String method, String id, Map body = null, UUID subject = owner) {
        send(method, "/api/v1/fuel-entries/${id}", body, subject)
    }

    private HttpResponse<String> send(String method, String path, Map body, UUID subject) {
        def builder = HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .header('Authorization', "Bearer ${token(subject.toString(), "${subject}@fuel-spec.invalid".toString())}".toString())
        if (body != null) builder.header('Content-Type', 'application/json')
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() :
                HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
        client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }
}