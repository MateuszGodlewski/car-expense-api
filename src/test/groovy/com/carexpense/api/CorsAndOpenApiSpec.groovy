package com.carexpense.api

import org.springframework.boot.test.web.server.LocalServerPort
import tools.jackson.databind.json.JsonMapper

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class CorsAndOpenApiSpec extends AbstractIntegrationSpec {
    private static final JsonMapper JSON = JsonMapper.builder().build()
    private static final String ISSUER = 'http://localhost:8081/realms/carexpense'

    @LocalServerPort int port
    HttpClient client = HttpClient.newHttpClient()

    def 'preflight allows the default frontend origin and requested method and headers'() {
        when:
        def response = preflight('http://localhost:4200')

        then:
        response.statusCode() == 200
        response.headers().firstValue('Access-Control-Allow-Origin').orElse(null) == 'http://localhost:4200'
        headerValues(response, 'Access-Control-Allow-Methods').contains('post')
        headerValues(response, 'Access-Control-Allow-Headers').containsAll(['authorization', 'content-type'])
    }

    def 'preflight rejects an untrusted origin'() {
        when:
        def response = preflight('http://untrusted.example')

        then:
        response.statusCode() == 403
        !response.headers().firstValue('Access-Control-Allow-Origin').isPresent()
    }

    def 'ordinary API request without a token remains unauthorized'() {
        when:
        def response = get('/api/v1/vehicles')

        then:
        response.statusCode() == 401
        response.headers().firstValue('Content-Type').orElse('').startsWith('application/json')
        def error = JSON.readValue(response.body(), Map)
        error.status == 401
        error.error == 'Unauthorized'
        error.code == 'UNAUTHORIZED'
        error.message == 'Authentication is required.'
        error.path == '/api/v1/vehicles'
        error.fieldErrors.empty
    }

    def 'OpenAPI describes global Keycloak authorization code security'() {
        when:
        def response = get('/v3/api-docs')

        then:
        response.statusCode() == 200

        when:
        def docs = JSON.readValue(response.body(), Map)
        def scheme = docs.components.securitySchemes.keycloak
        def flow = scheme.flows.authorizationCode

        then:
        scheme.type == 'oauth2'
        flow.authorizationUrl == "${ISSUER}/protocol/openid-connect/auth".toString()
        flow.tokenUrl == "${ISSUER}/protocol/openid-connect/token".toString()
        flow.scopes.keySet().containsAll(['openid', 'profile', 'email'])
        docs.security.any { it.containsKey('keycloak') }
        docs.components.schemas.ApiErrorResponse != null
        def operation = docs.paths['/api/v1/vehicles'].get
        operation != null
        !operation.containsKey('security') || operation.security.any { it.containsKey('keycloak') }
    }

    def 'Swagger configuration exposes OAuth client settings when available'() {
        when:
        def response = get('/v3/api-docs/swagger-config')

        then:
        response.statusCode() == 200

        when:
        def config = JSON.readValue(response.body(), Map)

        then:
        if (config.oauth != null) {
            assert config.oauth.clientId == 'carexpense-swagger'
            assert config.oauth.usePkceWithAuthorizationCodeGrant == true
        }
    }

    private HttpResponse<String> preflight(String origin) {
        def request = HttpRequest.newBuilder(URI.create("http://localhost:${port}/api/v1/vehicles"))
                .header('Origin', origin)
                .header('Access-Control-Request-Method', 'POST')
                .header('Access-Control-Request-Headers', 'Authorization, Content-Type')
                .method('OPTIONS', HttpRequest.BodyPublishers.noBody()).build()
        client.send(request, HttpResponse.BodyHandlers.ofString())
    }

    private HttpResponse<String> get(String path) {
        def request = HttpRequest.newBuilder(URI.create("http://localhost:${port}${path}"))
                .GET().build()
        client.send(request, HttpResponse.BodyHandlers.ofString())
    }

    private static List<String> headerValues(HttpResponse<String> response, String name) {
        response.headers().allValues(name).collectMany { it.split(',').collect { value -> value.trim().toLowerCase(Locale.ROOT) } }
    }
}