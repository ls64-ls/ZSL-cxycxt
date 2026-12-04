package edu.niit.rcyc.ai.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LlmModelView {

    private Long id;

    private String modelName;

    private String modelCode;

    private String provider;

    private String accessType;

    private String baseUrl;

    private Integer status;

    private Integer isCurrent;

    private String remark;

    private boolean apiKeyConfigured;

    private long callCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
