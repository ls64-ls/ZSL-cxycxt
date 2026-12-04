package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ProjectCaseRequest {

    @NotBlank(message = "案例名称不能为空")
    private String caseName;

    private Long courseId;

    private String difficulty;

    private String resourceUrl;

    private String description;
}
