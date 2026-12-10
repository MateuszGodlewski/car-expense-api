package com.carexpense.api

import com.carexpense.api.fuel.domain.FuelService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.LocalDate

class FuelAndExpenseControllerSpec extends AbstractIntegrationSpec {
    private static final UUID OWNER = UUID.fromString('00000000-0000-0000-0000-000000000001')
    private static final UUID OTHER = UUID.fromString('00000000-0000-0000-0000-000000000002')
    private static final JsonMapper JSON = JsonMapper.builder().build()

    @LocalServerPort int port
    @Autowired JdbcTemplate jdbc
    @Autowired FuelService fuelService
    HttpClient client = HttpClient.newHttpClient()
    UUID vehicle = UUID.randomUUID()
    UUID foreignVehicle = UUID.randomUUID()
    List<UUID> insertedUsers = []

    def setup() {
        [OWNER, OTHER].each { id ->
            if (jdbc.update('INSERT INTO users (id, external_id, email, display_name) VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING',
                    id, id.toString(), "${id}@fuel-spec.invalid".toString(), 'Test') == 1) insertedUsers << id
        }
        insertVehicle(vehicle, OWNER)
        insertVehicle(foreignVehicle, OTHER)
    }

    def cleanup() {
        [vehicle, foreignVehicle].each { jdbc.update('DELETE FROM vehicles WHERE id = ?', it) }
        insertedUsers.each { jdbc.update('DELETE FROM users WHERE id = ?', it) }
    }

    def 'expenses and fuel are persisted and history calculates full-to-full consumption'() {
        when:
        def maintenance = post('expenses', [category: 'MAINTENANCE', expenseDate: '2025-01-01', amount: 300,
                title: 'Service', maintenance: [workshopName: 'Garage']])
        def first = post('fuel-entries', fuel('2025-01-02', 1000, 40, 240, true))
        def partial = post('fuel-entries', fuel('2025-01-03', 1200, 10, 60, false))
        def last = post('fuel-entries', fuel('2025-01-04', 1500, 30, 180, true))

        then:
        [maintenance, first, partial, last]*.statusCode() == [201, 201, 201, 201]
        jdbc.queryForObject('SELECT count(*) FROM expenses WHERE vehicle_id = ?', Long, vehicle) == 4
        jdbc.queryForObject('SELECT count(*) FROM fuel_entries f JOIN expenses e ON e.id = f.expense_id WHERE e.vehicle_id = ?', Long, vehicle) == 3
        jdbc.queryForObject('SELECT count(*) FROM maintenance_entries m JOIN expenses e ON e.id = m.expense_id WHERE e.vehicle_id = ?', Long, vehicle) == 1

        when:
        def history = JSON.readValue(get('fuel-entries').body(), List)
        def expenses = JSON.readValue(get('expenses?size=2').body(), Map)

        then:
        history.size() == 3
        history[0].consumptionPer100Km == null
        history[1].consumptionPer100Km == null
        history[2].consumptionPer100Km == 8.00
        history[2].costPer100Km == 48.00
        expenses.content.size() == 2
        expenses.totalElements == 4
        expenses.content[0].expenseDate == '2025-01-04'
    }

    def 'foreign and missing vehicles cannot be read or modified'() {
        given:
        def id = foreign ? foreignVehicle : UUID.randomUUID()

        expect:
        request('GET', id, path, null).statusCode() == 404
        request('POST', id, path, payload).statusCode() == 404

        where:
        foreign | path           | payload
        true    | 'expenses'     | [category: 'TAX', expenseDate: '2025-01-01', amount: 50, title: 'Tax']
        true    | 'fuel-entries' | fuel('2025-01-01', 100, 10, 60, true)
        false   | 'expenses'     | [category: 'TAX', expenseDate: '2025-01-01', amount: 50, title: 'Tax']
        false   | 'fuel-entries' | fuel('2025-01-01', 100, 10, 60, true)
    }

    def 'database failure while saving fuel rolls back the expense as well'() {
        when:
        fuelService.create(vehicle, OWNER, LocalDate.parse('2025-01-01'), 60.00, 100, 'Fuel', null,
                -1.000, 6.000, true, null)

        then:
        thrown(Exception)
        jdbc.queryForObject('SELECT count(*) FROM expenses WHERE vehicle_id = ?', Long, vehicle) == 0
        jdbc.queryForObject('SELECT count(*) FROM fuel_entries f JOIN expenses e ON e.id = f.expense_id WHERE e.vehicle_id = ?', Long, vehicle) == 0
    }

    private void insertVehicle(UUID id, UUID owner) {
        jdbc.update('''INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type, currency, initial_odometer_km)
                       VALUES (?, ?, 'Test', 'Test', 2020, 'PETROL', 'PLN', 0)''', id, owner)
    }

    private static Map fuel(String date, int km, int liters, int amount, boolean full) {
        [date: date, odometerKm: km, liters: liters, amount: amount, pricePerLiter: 6, fullTank: full, title: 'Fuel']
    }

    private HttpResponse<String> get(String path) { request('GET', vehicle, path, null) }
    private HttpResponse<String> post(String path, Map payload) { request('POST', vehicle, path, payload) }

    private HttpResponse<String> request(String method, UUID id, String path, Map payload) {
        def builder = HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles/${id}/${path}"))
                .header('Authorization', "Bearer ${token(OWNER.toString())}".toString())
        if (method == 'POST') builder.header('Content-Type', 'application/json').POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload)))
        else builder.GET()
        client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }
}