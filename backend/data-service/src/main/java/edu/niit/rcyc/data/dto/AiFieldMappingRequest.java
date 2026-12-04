package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 调用 ai-service 字段映射能力的请求体。
 */
// Implements: [AC-AI-07]
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiFieldMappingRequest {

    /** 系统标准字段字典：key 为字段编码，value 为中文名称。 */
    private Map<String, String> databaseFields;

    /** 外部文件表头，顺序与文件列顺序一致。 */
    private List<String> headers;
}
