package edu.niit.rcyc.ai.dto;

import lombok.Data;

@Data
public class LlmModelRequest {

    private String modelName;

    private String modelCode;

    private String provider;

    private String accessType;

    private String baseUrl;

    /** 编辑时留空表示不修改已有 Key。 */
    private String apiKey;

    private Integer status;

    private String remark;
}
