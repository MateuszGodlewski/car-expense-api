package com.carexpense.api.analytics

import com.carexpense.api.analytics.domain.AnalyticsService
import com.carexpense.api.expense.domain.Expense
import com.carexpense.api.expense.domain.ExpenseCategory
import com.carexpense.api.expense.domain.ExpenseRepository
import com.carexpense.api.fuel.domain.FuelHistoryItem
import com.carexpense.api.fuel.domain.FuelService
import com.carexpense.api.vehicle.domain.Vehicle
import com.carexpense.api.vehicle.domain.VehicleService
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import spock.lang.Specification

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class AnalyticsServiceSpec extends Specification {
    def vehicles = Mock(VehicleService)
    def expenses = Mock(ExpenseRepository)
    def fuel = Mock(FuelService)
    def clock = Clock.fixed(Instant.parse('2026-12-10T00:00:00Z'), ZoneOffset.UTC)
    def service = new AnalyticsService(vehicles, expenses, fuel, clock)
    def vehicleId = UUID.randomUUID()
    def ownerId = UUID.randomUUID()
    def vehicle = Stub(Vehicle) { getInitialOdometerKm() >> 1000 }

    def 'calculates costs and weighted fuel statistics without counting fuel twice'() {
        given:
        def all = [expense(ExpenseCategory.FUEL, '210.00', 1600, '2026-12-01'),
                   expense(ExpenseCategory.MAINTENANCE, '100.00', null, '2026-11-01'),
                   expense(ExpenseCategory.TAX, '90.00', null, '2026-11-02')]
        def history = [fill(1000, '10', '2', true), fill(1100, '5', '4', false),
                       fill(1200, '15', '6', true), fill(1500, '10', '8', true)]

        when:
        def result = service.summary(vehicleId, ownerId)

        then:
        1 * vehicles.findById(ownerId, vehicleId) >> vehicle
        1 * expenses.findAllByVehicleId(vehicleId) >> all
        1 * fuel.history(vehicleId, ownerId) >> history
        result.totalCost() == 400.00
        result.costPerKm() == 0.67
        result.costPer100Km() == 66.67
        result.averageConsumptionPer100Km() == 6.00
        result.averagePricePerLiter() == 5.25
        result.categories().collectEntries { [(it.category()): it.percentage()] } ==
                [(ExpenseCategory.FUEL): 52.50, (ExpenseCategory.MAINTENANCE): 25.00, (ExpenseCategory.TAX): 22.50]
    }

    def 'empty history has no calculable averages'() {
        when:
        def result = service.summary(vehicleId, ownerId)

        then:
        1 * vehicles.findById(ownerId, vehicleId) >> vehicle
        1 * expenses.findAllByVehicleId(vehicleId) >> []
        1 * fuel.history(vehicleId, ownerId) >> []
        result.totalCost() == 0
        result.categories().empty
        result.costPerKm() == null
        result.costPer100Km() == null
        result.averageConsumptionPer100Km() == null
        result.averagePricePerLiter() == null
    }

    def 'monthly costs include empty months and exclude months outside the window'() {
        when:
        def result = service.monthly(vehicleId, ownerId)

        then:
        1 * vehicles.findById(ownerId, vehicleId) >> vehicle
        1 * expenses.findAllByVehicleId(vehicleId) >> [expense(ExpenseCategory.TAX, '10.00', null, '2025-12-31'),
                expense(ExpenseCategory.TAX, '20.00', null, '2026-01-01'),
                expense(ExpenseCategory.FUEL, '5.00', null, '2026-01-02')]
        result.size() == 12
        result.first().month() == '2026-01'
        result.first().amount() == 25.00
        result.last().month() == '2026-12'
        result.last().amount() == 0
    }

    def 'rejects inaccessible vehicles before querying expenses'() {
        when:
        service."$method"(vehicleId, ownerId)

        then:
        1 * vehicles.findById(ownerId, vehicleId) >> { throw new ResponseStatusException(HttpStatus.NOT_FOUND) }
        0 * expenses._
        0 * fuel._
        thrown(ResponseStatusException)

        where:
        method << ['summary', 'monthly']
    }

    private Expense expense(ExpenseCategory category, String amount, Integer odometer, String date) {
        new Expense(vehicleId, category, LocalDate.parse(date), new BigDecimal(amount), odometer, 'Test', null)
    }

    private FuelHistoryItem fill(Integer odometer, String liters, String price, boolean full) {
        new FuelHistoryItem(UUID.randomUUID(), LocalDate.parse('2026-01-01'), 1.00, odometer,
                new BigDecimal(liters), new BigDecimal(price), full, null, null, null)
    }
}