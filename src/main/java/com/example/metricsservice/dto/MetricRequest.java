package com.example.metricsservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricRequest {

    @NotNull(message = "timestamp is required")
    @Schema(description = "ISO 8601 date and time with timezone offset", example = "2026-06-26T16:00:00+03:00")
    private OffsetDateTime timestamp;

    @NotNull(message = "value is required")
    @Positive(message = "value must be greater than 0")
    @Schema(description = "Numeric metric value (must be greater than 0)", example = "45.5")
    private Double value;

    @NotNull(message = "payload is required")
    @Schema(description = "Arbitrary JSON metadata payload", example = "{\"sensor\": \"temp-1\", \"status\": \"OK\"}")
    private Map<String, Object> payload;
}
