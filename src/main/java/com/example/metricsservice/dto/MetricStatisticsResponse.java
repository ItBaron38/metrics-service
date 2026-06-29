package com.example.metricsservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MetricStatisticsResponse {
    private Long count;
    private Double avg;
    private Double min;
    private Double max;
}
