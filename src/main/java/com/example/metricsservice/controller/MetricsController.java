package com.example.metricsservice.controller;

import com.example.metricsservice.dto.MetricRequest;
import com.example.metricsservice.dto.MetricStatisticsResponse;
import com.example.metricsservice.service.MetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/metrics")
@RequiredArgsConstructor
@Tag(name = "Metrics", description = "Endpoints for collecting and aggregating metrics")
public class MetricsController {

    private final MetricsService metricsService;

    @PostMapping
    @Operation(summary = "Submit a metric", description = "Saves a metric. Subject to rate limits (10 rps per client, 1000 rps globally). Requires JWT.")
    @ApiResponse(responseCode = "201", description = "Metric saved successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request payload")
    @ApiResponse(responseCode = "401", description = "Unauthorized - invalid or missing JWT")
    @ApiResponse(responseCode = "429", description = "Too Many Requests - rate limit exceeded")
    public ResponseEntity<Void> submitMetric(@Valid @RequestBody MetricRequest request) {
        metricsService.saveMetric(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    @Operation(summary = "Get metrics statistics", description = "Aggregates count, avg, min, and max metric values in the specified timeframe. Subject to rate limits (10 rps per client). Requires JWT.")
    @ApiResponse(responseCode = "200", description = "Statistics calculated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid date range parameters")
    @ApiResponse(responseCode = "401", description = "Unauthorized - invalid or missing JWT")
    @ApiResponse(responseCode = "429", description = "Too Many Requests - rate limit exceeded")
    public ResponseEntity<MetricStatisticsResponse> getStatistics(
            @Parameter(description = "Start timestamp in ISO 8601 format with timezone offset", example = "2026-06-26T00:00:00+03:00")
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @Parameter(description = "End timestamp in ISO 8601 format with timezone offset", example = "2026-06-26T23:59:59+03:00")
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to
    ) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' timestamp must be before 'to' timestamp");
        }
        MetricStatisticsResponse stats = metricsService.getStatistics(from, to);
        return ResponseEntity.ok(stats);
    }
}
