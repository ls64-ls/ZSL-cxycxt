package edu.niit.rcyc.ai.assist;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导入文件表头字段映射响应。
 */
// Implements: [AC-AI-07]
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FieldMappingResponse {

    private String provider;

    private String model;

    private boolean fallback;

    private String note;

    private List<FieldMappingItem> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldMappingItem {

        private String mappingField;

        private String fieldKey;

        private String fieldValue;

        private String matchType;

        private String level;

        private String status;
    }
}
