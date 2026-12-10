package com.carexpense.api.vehicle

import com.carexpense.api.AbstractIntegrationSpec
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class VehicleSecuritySpec extends AbstractIntegrationSpec {

    @LocalServerPort
    int port

    @Autowired
    JdbcTemplate jdbc

    HttpClient client = HttpClient.newHttpClient()
    UUID owner = UUID.randomUUID()
    UUID vehicle = UUID.randomUUID()
    String subjectA = UUID.randomUUID().toString()
    String subjectB = UUID.randomUUID().toString()

    def setup() {
        jdbc.update('INSERT INTO users (id, external_id, email, display_name) VALUES (?, ?, ?, ?)',
                owner, subjectB, "${owner}@vehicle-security-spec.invalid".toString(), 'Security test')
        jdbc.update('''INSERT INTO vehicles (id, owner_id, make, model, production_year, fuel_type, currency, initial_odometer_km)
                       VALUES (?, ?, ?, ?, ?, ?, ?, ?)''', vehicle, owner, 'Security', 'Test', 2020, 'PETROL', 'PLN', 100)
    }

    def cleanup() {
        jdbc.update('DELETE FROM vehicles WHERE id = ?', vehicle)
        jdbc.update('DELETE FROM users WHERE id = ?', owner)
        jdbc.update('DELETE FROM users WHERE external_id = ?', subjectA)
    }

    def 'unauthenticated #method request to #target is rejected'() {
        given:
        def path = target == 'collection' ? '/api/v1/vehicles' : "/api/v1/vehicles/${vehicle}"
        def request = HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .method(method, HttpRequest.BodyPublishers.noBody()).build()

        when:
        def response = client.send(request, HttpResponse.BodyHandlers.ofString())

        then:
        jdbc.queryForObject('SELECT count(*) FROM vehicles WHERE id = ? AND owner_id = ?', Long, vehicle, owner) == 1
        response.statusCode() == 401

        where:
        method   | target
        'GET'    | 'collection'
        'GET'    | 'detail'
        'DELETE' | 'detail'
    }

    def 'user A cannot list, read or delete user B vehicle, while B can read it'() {
        when:
        def list = request('GET', '/api/v1/vehicles', subjectA)
        def foreignGet = request('GET', "/api/v1/vehicles/${vehicle}", subjectA)
        def foreignDelete = request('DELETE', "/api/v1/vehicles/${vehicle}", subjectA)
        def ownerGet = request('GET', "/api/v1/vehicles/${vehicle}", subjectB)

        then:
        list.statusCode() == 200
        !JsonMapper.builder().build().readValue(list.body(), List)*.id.contains(vehicle.toString())
        foreignGet.statusCode() == 404
        foreignDelete.statusCode() == 404
        jdbc.queryForObject('SELECT count(*) FROM vehicles WHERE id = ? AND owner_id = ?', Long, vehicle, owner) == 1
        ownerGet.statusCode() == 200
    }

    def 'owner can delete their vehicle'() {
        when:
        def response = request('DELETE', "/api/v1/vehicles/${vehicle}", subjectB)

        then:
        response.statusCode() == 204
        jdbc.queryForObject('SELECT count(*) FROM vehicles WHERE id = ?', Long, vehicle) == 0
    }

    private HttpResponse<String> request(String method, String path, String subject) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .header('Authorization', "Bearer ${token(subject)}".toString())
                .method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString())
    }
}