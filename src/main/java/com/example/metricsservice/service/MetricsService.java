package com.example.metricsservice.service;

import com.example.metricsservice.dto.MetricRequest;
import com.example.metricsservice.dto.MetricStatisticsResponse;
import com.example.metricsservice.entity.MetricEntity;
import com.example.metricsservice.repository.MetricRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class MetricsService {

    private final MetricRepository metricRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public MetricEntity saveMetric(MetricRequest request) {
        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(request.getPayload());
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON payload", e);
        }

        MetricEntity entity = MetricEntity.builder()
                .timestamp(request.getTimestamp().toInstant())
                .value(request.getValue())
                .payload(payloadJson)
                .build();

        return metricRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public MetricStatisticsResponse getStatistics(OffsetDateTime from, OffsetDateTime to) {
        MetricStatisticsResponse stats = metricRepository.getStatistics(from.toInstant(), to.toInstant());

        // Handle edge case when there are no records in the specified timeframe
        if (stats == null || stats.getCount() == null || stats.getCount() == 0) {
            return new MetricStatisticsResponse(0L, 0.0, 0.0, 0.0);
        }

        return stats;
    }
}
