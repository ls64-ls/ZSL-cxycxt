package edu.niit.rcyc.ai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 大模型接入配置：一行代表一个可调用的模型，is_current=1 的那一行用于实际抽取。
 */
@Data
@TableName("llm_model")
public class LlmModel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String modelName;

    private String modelCode;

    private String provider;

    private String accessType;

    private String baseUrl;

    private String apiKey;

    private Integer status;

    private Integer isCurrent;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
