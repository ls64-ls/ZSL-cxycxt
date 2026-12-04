package edu.niit.rcyc.data.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Elasticsearch 岗位文档（index: job_sample）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JobSampleDocument {

    private Long jobId;

    private String jobTitle;

    private String companyName;

    private String region;

    private String city;

    private String description;

    private String skills;

    private Integer salaryMin;

    private Integer salaryMax;

    private String education;

    private String experience;

    private String sourceUrl;

    private String collectedAt;

    private String importTaskId;

    /**
     * 语义检索向量（dense_vector），由 rcyc.embedding.provider 决定生成方式。
     */
    private float[] embedding;
}
