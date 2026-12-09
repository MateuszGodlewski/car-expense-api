package com.carexpense.api

import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired

class CarExpenseApiApplicationSpec extends AbstractIntegrationSpec {

    @Autowired
    Flyway flyway

    def "should load Spring application context and apply Flyway migrations on PostgreSQL container"() {
        expect: "Postgres container is running"
        AbstractIntegrationSpec.postgres.isRunning()

        and: "Flyway has successfully applied at least the initial migration"
        flyway.info().applied().length >= 1
    }
}
