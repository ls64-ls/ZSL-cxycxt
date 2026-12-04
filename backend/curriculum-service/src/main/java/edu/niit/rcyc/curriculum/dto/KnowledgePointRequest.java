package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class KnowledgePointRequest {

    @NotBlank(message = "知识点名称不能为空")
    private String pointName;

    @NotBlank(message = "知识点类型不能为空")
    private String pointType;

    private String description;
}
