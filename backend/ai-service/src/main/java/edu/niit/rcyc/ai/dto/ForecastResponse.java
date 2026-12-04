package edu.niit.rcyc.ai.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ForecastResponse {

    private String region;

    private String model;

    private List<ForecastPoint> points;

    private LocalDateTime generatedAt;

    private String warning;
}
