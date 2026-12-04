package edu.niit.rcyc.ai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("extraction_result")
public class ExtractionResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long jobId;

    private String skills;

    private String tools;

    private String abilities;

    private String rawResponse;

    private String modelName;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
