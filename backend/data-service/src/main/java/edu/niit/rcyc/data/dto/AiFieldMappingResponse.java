package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * ai-service 字段映射结果。provider/model/fallback 用于标注结果来源。
 */
// Implements: [AC-AI-07]
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiFieldMappingResponse {

    private String provider;

    private String model;

    private boolean fallback;

    private String note;

    private List<Item> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {

        private String mappingField;

        private String fieldKey;

        private String fieldValue;

        private String matchType;

        private String level;

        private String status;
    }
}
