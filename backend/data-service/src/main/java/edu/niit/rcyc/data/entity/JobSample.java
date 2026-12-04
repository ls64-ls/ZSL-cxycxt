package edu.niit.rcyc.data.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("job_sample")
public class JobSample {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String jobTitle;

    private String companyName;

    private Long companyId;

    private String industry;

    private String companyScale;

    private String companyAddress;

    private String region;

    private String city;

    private Integer salaryMin;

    private Integer salaryMax;

    private String education;

    private String experience;

    private String headcount;

    private String jobStatus;

    private String description;

    private String skillsRequired;

    private String sourceUrl;

    private String sourceChannel;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime collectedAt;

    private String importTaskId;

    private BigDecimal qualityScore;

    private Integer dataStatus;

    @JsonIgnore
    @TableLogic
    private Integer deleted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
