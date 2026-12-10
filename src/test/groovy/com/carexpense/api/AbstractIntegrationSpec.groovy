package com.carexpense.api


import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException
import org.testcontainers.postgresql.PostgreSQLContainer
import spock.lang.Specification
import tools.jackson.databind.json.JsonMapper

import java.time.Instant

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestJwtConfiguration)
abstract class AbstractIntegrationSpec extends Specification {

    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")

    static {
        postgres.start()
    }

    static String token(String subject, String email = "${subject}@integration.invalid".toString(), String name = 'Test User') {
        def json = JsonMapper.builder().build().writeValueAsString([sub: subject, email: email, name: name])
        Base64.urlEncoder.withoutPadding().encodeToString(json.getBytes('UTF-8'))
    }

    @TestConfiguration
    static class TestJwtConfiguration {
        @Bean
        @Primary
        JwtDecoder testJwtDecoder() {
            return { String value ->
                try {
                    def claims = JsonMapper.builder().build().readValue(Base64.urlDecoder.decode(value), Map)
                    return Jwt.withTokenValue(value).header('alg', 'test')
                            .subject(claims.sub as String).claim('email', claims.email).claim('name', claims.name)
                            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build()
                } catch (Exception ex) {
                    throw new JwtException('Invalid test token', ex)
                }
            } as JwtDecoder
        }
    }
}