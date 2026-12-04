package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class AdviceCreateRequest {

    @NotBlank(message = "建议标题不能为空")
    @Size(max = 200, message = "建议标题不能超过 200 字符")
    private String title;

    @NotBlank(message = "建议内容不能为空")
    private String content;
}
