package com.example.metricsservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("METRICS")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricEntity {

    @Id
    private Long id;

    @Column("METRIC_TIMESTAMP")
    private Instant timestamp;

    @Column("METRIC_VALUE")
    private Double value;

    @Column("PAYLOAD")
    private String payload;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MetricEntity that)) {
            return false;
        }
        return getId() != null && getId().equals(that.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
