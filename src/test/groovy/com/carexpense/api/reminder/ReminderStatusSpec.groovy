package com.carexpense.api.reminder

import com.carexpense.api.reminder.domain.Reminder
import com.carexpense.api.reminder.domain.ReminderService
import com.carexpense.api.reminder.domain.ReminderStatus
import com.carexpense.api.reminder.domain.ReminderType
import spock.lang.Specification
import spock.lang.Unroll

import java.time.LocalDate

class ReminderStatusSpec extends Specification {
    @Unroll
    def "status uses both targets and completion: #expected"() {
        given:
        def today = LocalDate.of(2026, 1, 10)
        def reminder = new Reminder(UUID.randomUUID(), 'Test', ReminderType.SERVICE, date, target, null)
        if (completed) reminder.complete()

        expect:
        ReminderService.details(reminder, mileage, today).status() == expected

        where:
        date                       | target | mileage | completed || expected
        LocalDate.of(2026, 1, 9)  | null   | 100     | false     || ReminderStatus.OVERDUE
        LocalDate.of(2026, 1, 10) | null   | 100     | false     || ReminderStatus.UPCOMING
        null                       | 100    | 101     | false     || ReminderStatus.OVERDUE
        null                       | 100    | 100     | false     || ReminderStatus.UPCOMING
        LocalDate.of(2027, 1, 1)  | 100    | 101     | false     || ReminderStatus.OVERDUE
        LocalDate.of(2026, 1, 9)  | 100    | 101     | true      || ReminderStatus.COMPLETED
    }
}