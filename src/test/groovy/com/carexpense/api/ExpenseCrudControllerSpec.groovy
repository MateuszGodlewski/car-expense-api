package com.carexpense.api

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class ExpenseCrudControllerSpec extends AbstractIntegrationSpec {
    private static final UUID OWNER = UUID.fromString('00000000-0000-0000-0000-000000000001')
    private static final UUID OTHER = UUID.fromString('00000000-0000-0000-0000-000000000002')
    private static final JsonMapper JSON = JsonMapper.builder().build()
    @LocalServerPort int port
    @Autowired JdbcTemplate jdbc
    HttpClient client = HttpClient.newHttpClient()
    UUID vehicle = UUID.randomUUID()
    UUID expense = UUID.randomUUID()
    List<UUID> insertedUsers = []

    def setup() {
        [OWNER, OTHER].each { id ->
            if (jdbc.update('INSERT INTO users (id, external_id, email, display_name) VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING',
                    id, id.toString(), "${id}@expense-crud.invalid".toString(), 'Test') == 1) insertedUsers << id
        }
        jdbc.update("INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type, currency, initial_odometer_km) VALUES (?, ?, 'Test', 'Test', 2020, 'PETROL', 'PLN', 0)", vehicle, OWNER)
        jdbc.update("INSERT INTO expenses (id, vehicle_id, category, expense_date, amount, title) VALUES (?, ?, 'TAX', '2025-01-01', 10, 'Tax')", expense, vehicle)
    }

    def cleanup() {
        jdbc.update('DELETE FROM vehicles WHERE id = ?', vehicle)
        insertedUsers.each { jdbc.update('DELETE FROM users WHERE id = ?', it) }
    }

    def 'update creates, modifies and removes maintenance details and delete removes the expense'() {
        given:
        def body = [category: 'MAINTENANCE', expenseDate: '2025-01-02', amount: 25, title: 'Service',
                    maintenance: [workshopName: 'Garage', replacedParts: 'Filter', warrantyUntil: '2026-01-01']]

        when:
        def created = request('PUT', OWNER, body)

        then:
        created.statusCode() == 200
        JSON.readValue(created.body(), Map).maintenance.workshopName == 'Garage'
        jdbc.queryForObject('SELECT count(*) FROM maintenance_entries WHERE expense_id = ?', Long, expense) == 1

        when:
        body.maintenance.workshopName = 'New garage'
        def updated = request('PUT', OWNER, body)

        then:
        updated.statusCode() == 200
        JSON.readValue(updated.body(), Map).maintenance.workshopName == 'New garage'

        when:
        body.category = 'TAX'
        body.remove('maintenance')
        def changed = request('PUT', OWNER, body)

        then:
        changed.statusCode() == 200
        jdbc.queryForObject('SELECT count(*) FROM maintenance_entries WHERE expense_id = ?', Long, expense) == 0

        when:
        def deleted = request('DELETE', OWNER, null)

        then:
        deleted.statusCode() == 204
        jdbc.queryForObject('SELECT count(*) FROM expenses WHERE id = ?', Long, expense) == 0
    }

    def 'other users cannot update or delete an expense'() {
        expect:
        request('PUT', OTHER, [category: 'TAX', expenseDate: '2025-01-01', amount: 10, title: 'Tax']).statusCode() == 404
        request('DELETE', OTHER, null).statusCode() == 404
    }

    private HttpResponse<String> request(String method, UUID user, Map body) {
        def builder = HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/expenses/${expense}"))
                .header('Authorization', "Bearer ${token(user.toString())}".toString())
        if (body != null) builder.header('Content-Type', 'application/json').method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
        else builder.method(method, HttpRequest.BodyPublishers.noBody())
        client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }
}