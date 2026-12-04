package edu.niit.rcyc.data.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 供 ai-service 抽取使用的岗位字段。
 */
@Data
@NoArgsConstructor
public class JobInternalVO {

    private Long id;

    private String jobTitle;

    private String companyName;

    private String region;

    private String description;

    private String skillsRequired;

    private String education;

    private String experience;
}
