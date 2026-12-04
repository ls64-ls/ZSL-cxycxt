package edu.niit.rcyc.curriculum.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AdjustmentItemView {

    private Long id;

    private Integer planYear;

    private String suggestionNo;

    private String category;

    private String priority;

    private String title;

    private String basis;

    private List<AdjustmentMetric> metrics;

    private String ownerUnit;

    private String impactScope;

    private String status;

    private String adoptedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime adoptedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime generatedAt;
}
