package edu.niit.rcyc.ai.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ForecastHistoryItem {

    private Long id;

    private String region;

    private String month;

    private Integer demand;

    private String model;

    private LocalDateTime createdAt;
}
