package edu.niit.rcyc.ai.assist;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * 导入文件表头与标准字段字典的映射请求。
 */
// Implements: [AC-AI-07]
@Data
public class FieldMappingRequest {

    private Map<String, String> databaseFields;

    private List<String> headers;
}
