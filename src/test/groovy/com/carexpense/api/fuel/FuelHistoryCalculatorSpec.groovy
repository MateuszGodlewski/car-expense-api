package com.carexpense.api.fuel

import com.carexpense.api.expense.ExpenseGateway.FuelExpense
import com.carexpense.api.fuel.domain.FuelEntry
import com.carexpense.api.fuel.domain.FuelHistoryCalculator
import spock.lang.Specification
import spock.lang.Unroll

import java.time.LocalDate

class FuelHistoryCalculatorSpec extends Specification {
    def calculator = new FuelHistoryCalculator()

    def "full-to-full calculation includes partial refills and preserves order"() {
        given:
        def ids = (1..5).collect { UUID.randomUUID() }
        def expenses = [
                expense(ids[0], 50.00, 900),
                expense(ids[1], 100.00, 1000),
                expense(ids[2], 30.00, 1100),
                expense(ids[3], 90.00, 1300),
                expense(ids[4], 60.00, 1500)
        ]
        def entries = [
                entry(ids[0], 5.000, false), entry(ids[1], 10.000, true),
                entry(ids[2], 5.000, false), entry(ids[3], 15.000, true),
                entry(ids[4], 10.000, true)
        ].collectEntries { [(it.expenseId): it] }

        when:
        def result = calculator.calculate(expenses, entries)

        then:
        result*.expenseId() == ids
        result[0..2].every { it.consumptionPer100Km() == null && it.costPer100Km() == null }
        result[3].consumptionPer100Km() == 6.67
        result[3].costPer100Km() == 40.00
        result[4].consumptionPer100Km() == 5.00
        result[4].costPer100Km() == 30.00
    }

    @Unroll
    def "missing or nonpositive distance (#start, #end) produces no result and resets baseline"() {
        given:
        def ids = (1..3).collect { UUID.randomUUID() }
        def expenses = [expense(ids[0], 10.00, start), expense(ids[1], 20.00, end),
                        expense(ids[2], 30.00, next)]
        def entries = ids.collectEntries { [(it): entry(it, 10.000, true)] }

        when:
        def result = calculator.calculate(expenses, entries)

        then:
        result[0].consumptionPer100Km() == null
        result[1].consumptionPer100Km() == null
        result[1].costPer100Km() == null
        result[2].consumptionPer100Km() == expected

        where:
        start | end  | next | expected
        null  | 1000 | 1100 | 10.00
        1000  | null | 1100 | null
        1000  | 1000 | 1100 | 10.00
        1000  | 900  | 1100 | 5.00
    }

    def "empty history and missing entry"() {
        expect:
        calculator.calculate([], [:]).empty

        when:
        calculator.calculate([expense(UUID.randomUUID(), 1.00, 0)], [:])

        then:
        thrown(IllegalStateException)
    }

    private static FuelExpense expense(UUID id, BigDecimal amount, Integer odometer) {
        new FuelExpense(id, LocalDate.of(2026, 1, 1), amount, odometer)
    }

    private static FuelEntry entry(UUID id, BigDecimal liters, boolean full) {
        new FuelEntry(id, liters, 6.000, full, null)
    }
}