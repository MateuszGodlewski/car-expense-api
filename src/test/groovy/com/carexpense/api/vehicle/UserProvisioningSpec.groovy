package com.carexpense.api.vehicle

import com.carexpense.api.AbstractIntegrationSpec
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class UserProvisioningSpec extends AbstractIntegrationSpec {
    @LocalServerPort int port
    @Autowired JdbcTemplate jdbc
    HttpClient client = HttpClient.newHttpClient()
    String subject = UUID.randomUUID().toString()

    def cleanup() {
        jdbc.update('DELETE FROM users WHERE external_id = ?', subject)
    }

    def 'JWT identity is provisioned once and updated on subsequent requests'() {
        given:
        assert jdbc.queryForObject('SELECT count(*) FROM users WHERE external_id = ?', Long, subject) == 0

        when:
        def first = get(token(subject, 'first@jit.invalid', 'First Name'))

        then:
        first.statusCode() == 200
        def created = jdbc.queryForMap('SELECT id, email, display_name FROM users WHERE external_id = ?', subject)
        created.email == 'first@jit.invalid'
        created.display_name == 'First Name'

        when:
        def second = get(token(subject, 'updated@jit.invalid', 'Updated Name'))

        then:
        second.statusCode() == 200
        jdbc.queryForObject('SELECT count(*) FROM users WHERE external_id = ?', Long, subject) == 1
        def updated = jdbc.queryForMap('SELECT id, email, display_name FROM users WHERE external_id = ?', subject)
        updated.id == created.id
        updated.email == 'updated@jit.invalid'
        updated.display_name == 'Updated Name'
    }

    private HttpResponse<String> get(String jwt) {
        client.send(HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles"))
                .header('Authorization', "Bearer ${jwt}".toString()).GET().build(), HttpResponse.BodyHandlers.ofString())
    }
}