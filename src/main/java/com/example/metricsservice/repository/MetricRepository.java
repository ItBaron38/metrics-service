package com.example.metricsservice.repository;

import com.example.metricsservice.dto.MetricStatisticsResponse;
import com.example.metricsservice.entity.MetricEntity;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface MetricRepository extends CrudRepository<MetricEntity, Long> {

    @Query("SELECT COUNT(*) AS count, " +
            "AVG(metric_value) AS avg, " +
            "MIN(metric_value) AS min, " +
            "MAX(metric_value) AS max " +
            "FROM metrics " +
            "WHERE metric_timestamp >= :from AND metric_timestamp <= :to")
    MetricStatisticsResponse getStatistics(
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
