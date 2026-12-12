package com.carexpense.api.expense

import com.carexpense.api.expense.domain.ExpenseCategory
import com.carexpense.api.expense.domain.ExpenseRepository
import com.carexpense.api.expense.domain.ExpenseService
import com.carexpense.api.vehicle.domain.VehicleService
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import spock.lang.Specification
import spock.lang.Unroll

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ExpenseServiceSpec extends Specification {
    def repository = Mock(ExpenseRepository)
    def vehicles = Stub(VehicleService)
    def clock = Clock.fixed(Instant.parse('2020-01-01T23:30:00Z'), ZoneId.of('Europe/Warsaw'))
    def service = new ExpenseService(repository, vehicles, clock, Mock(ApplicationEventPublisher))

    @Unroll
    def "expense date #date is accepted relative to the clock's local date"() {
        when:
        service.create(UUID.randomUUID(), UUID.randomUUID(), ExpenseCategory.OTHER, date,
                10.00, null, 'Expense', null, null)

        then:
        1 * repository.save(_)

        where:
        date << [LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2)]
    }

    def "future expense date is rejected relative to the clock's local date"() {
        when:
        service.create(UUID.randomUUID(), UUID.randomUUID(), ExpenseCategory.OTHER, LocalDate.of(2020, 1, 3),
                10.00, null, 'Expense', null, null)

        then:
        def exception = thrown(ResponseStatusException)
        exception.statusCode == HttpStatus.BAD_REQUEST
        0 * repository.save(_)
    }
}