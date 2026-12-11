package com.carexpense.api.analytics.api;

import com.carexpense.api.analytics.domain.AnalyticsService;
import com.carexpense.api.common.CurrentUserProvider;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/v1/vehicles/{vehicleId}/analytics", produces = MediaType.APPLICATION_JSON_VALUE)
public class AnalyticsController {
    private final AnalyticsService analytics;
    private final CurrentUserProvider currentUserProvider;

    public AnalyticsController(AnalyticsService analytics, CurrentUserProvider currentUserProvider) {
        this.analytics = analytics;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/summary")
    public ResponseEntity<AnalyticsService.Summary> summary(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(analytics.summary(vehicleId, currentUserProvider.getCurrentUserId()));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<AnalyticsService.MonthlyCost>> monthly(@PathVariable UUID vehicleId) {
        return ResponseEntity.ok(analytics.monthly(vehicleId, currentUserProvider.getCurrentUserId()));
    }
}