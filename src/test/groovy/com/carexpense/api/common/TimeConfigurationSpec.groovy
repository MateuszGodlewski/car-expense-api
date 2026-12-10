package com.carexpense.api.common

import com.carexpense.api.expense.api.CreateExpenseRequest
import com.carexpense.api.expense.domain.ExpenseCategory
import com.carexpense.api.fuel.api.CreateFuelRequest
import jakarta.validation.Validator
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import spock.lang.Specification

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TimeConfigurationSpec extends Specification {
    def 'application clock uses UTC'() {
        expect:
        new TimeConfiguration().clock().zone == ZoneOffset.UTC
    }

    def 'expense and fuel date validation use the injected clock around midnight'() {
        given:
        def runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration))
                .withUserConfiguration(TimeConfiguration, FixedClockConfiguration)

        expect:
        runner.run { context ->
            def validator = context.getBean(Validator)
            def today = LocalDate.of(2020, 1, 1)
            [today.minusDays(1), today, today.plusDays(1)].each { date ->
                def expense = new CreateExpenseRequest(ExpenseCategory.OTHER, date, 10.00, null, 'Expense', null, null)
                def fuel = new CreateFuelRequest(date, 10.00, null, 'Fuel', null, 1.000, 1.000, true, null)
                assert validator.validate(expense).empty == !date.isAfter(today)
                assert validator.validate(fuel).empty == !date.isAfter(today)
            }
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfiguration {
        @Bean
        @Primary
        Clock fixedClock() {
            Clock.fixed(Instant.parse('2020-01-01T23:30:00Z'), ZoneOffset.UTC)
        }
    }
}