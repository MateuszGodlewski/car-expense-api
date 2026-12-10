package com.carexpense.api.common

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.HttpServer
import org.springframework.security.oauth2.jwt.JwtException
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Unroll

import java.time.Instant

class JwtDecoderSpec extends Specification {
    private static final String ISSUER = 'https://issuer.example.test'

    @Shared RSAKey key
    @Shared RSAKey otherKey
    @Shared HttpServer server
    @Shared def decoder

    def setupSpec() {
        key = new RSAKeyGenerator(2048).keyID('test-key').generate()
        otherKey = new RSAKeyGenerator(2048).keyID('test-key').generate()
        def jwks = new JWKSet(key.toPublicJWK()).toString().getBytes('UTF-8')
        server = HttpServer.create(new InetSocketAddress('127.0.0.1', 0), 0)
        server.createContext('/jwks') { exchange ->
            exchange.responseHeaders.set('Content-Type', 'application/json')
            exchange.sendResponseHeaders(200, jwks.length)
            exchange.responseBody.withCloseable { it.write(jwks) }
        }
        server.start()
        decoder = new SecurityConfiguration().jwtDecoder(ISSUER, "http://127.0.0.1:${server.address.port}/jwks".toString())
    }

    def cleanupSpec() {
        server?.stop(0)
    }

    def 'accepts a correctly signed JWT with valid claims'() {
        when:
        def jwt = decoder.decode(token())

        then:
        jwt.subject == 'user-1'
        jwt.getClaimAsString('email') == 'user@example.test'
        jwt.getClaimAsString('name') == 'Test User'
        jwt.issuer.toString() == ISSUER
    }

    def 'rejects a JWT signed with a different RSA key'() {
        when:
        decoder.decode(token([:], otherKey))

        then:
        thrown(JwtException)
    }

    @Unroll
    def 'rejects JWT with #description'() {
        when:
        decoder.decode(token(overrides))

        then:
        thrown(JwtException)

        where:
        description       | overrides
        'wrong issuer'    | [iss: 'https://other.example.test']
        'missing issuer'  | [iss: null]
        'expired token'   | [exp: Date.from(Instant.now().minusSeconds(300))]
        'missing subject' | [sub: null]
        'missing email'   | [email: null]
        'missing name'    | [name: null]
    }

    private String token(Map overrides = [:], RSAKey signingKey = key) {
        def claims = [iss: ISSUER, sub: 'user-1', email: 'user@example.test', name: 'Test User',
                      iat: Date.from(Instant.now()), exp: Date.from(Instant.now().plusSeconds(300))] + overrides
        def builder = new JWTClaimsSet.Builder()
        claims.each { name, value ->
            if (value != null) {
                builder.claim(name, value)
            }
        }
        def jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID('test-key').build(), builder.build())
        jwt.sign(new RSASSASigner(signingKey))
        jwt.serialize()
    }
}