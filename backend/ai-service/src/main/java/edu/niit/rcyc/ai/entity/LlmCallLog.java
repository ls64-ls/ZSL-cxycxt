package edu.niit.rcyc.ai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("llm_call_log")
public class LlmCallLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String requestId;

    private String modelName;

    private Integer promptTokens;

    private Integer completionTokens;

    private Integer latencyMs;

    private String status;

    private String errorMessage;

    private LocalDateTime createdAt;
}
