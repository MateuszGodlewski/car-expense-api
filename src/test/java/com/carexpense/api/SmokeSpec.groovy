package com.carexpense.api

import spock.lang.Specification

class SmokeSpec extends Specification {

    def "should verify Spock 2.5 and Groovy 5 on Java 25"() {
        given:
        def fuelLiters = 45.0
        def distanceKm = 600.0

        when:
        def consumption = (fuelLiters / distanceKm) * 100

        then:
        consumption == 7.5
    }
}