package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AdviceApproveRequest {

    @NotBlank(message = "审批结论不能为空")
    private String decision;

    @Size(max = 500, message = "审批意见不能超过 500 字符")
    private String comment;
}
