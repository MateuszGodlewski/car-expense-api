package com.carexpense.api.common

import com.carexpense.api.AbstractIntegrationSpec
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class ErrorHandlingSpec extends AbstractIntegrationSpec {
    private static final JsonMapper JSON = JsonMapper.builder().build()

    @LocalServerPort
    int port

    HttpClient client = HttpClient.newHttpClient()

    def 'unexpected failures return a safe generic error body'() {
        when:
        def response = client.send(HttpRequest.newBuilder(
                URI.create("http://localhost:${port}/api/v1/test/unexpected-error"))
                .header('Authorization', "Bearer ${token(UUID.randomUUID().toString())}".toString())
                .GET().build(), HttpResponse.BodyHandlers.ofString())

        then:
        response.statusCode() == 500
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/json')
        def error = JSON.readValue(response.body(), Map)
        error.status == 500
        error.error == 'Internal Server Error'
        error.code == 'INTERNAL_ERROR'
        error.message == 'An unexpected error occurred.'
        error.path == '/api/v1/test/unexpected-error'
        error.fieldErrors.empty
        !response.body().contains('database-password')
        !response.body().contains('IllegalStateException')
        !response.body().contains('stackTrace')
    }

    @RestController
    @RequestMapping('/api/v1/test')
    static class TestFailureController {
        @GetMapping('/unexpected-error')
        void fail() {
            throw new IllegalStateException('database-password leaked')
        }
    }
}
