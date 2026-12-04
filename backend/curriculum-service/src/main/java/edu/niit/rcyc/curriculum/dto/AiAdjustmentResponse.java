package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import java.util.List;

/**
 * ai-service 返回的专业调整建议。
 */
// Implements: [REQ-47] [AC-AI-08]
@Data
public class AiAdjustmentResponse {

    private String provider;

    private String model;

    private boolean fallback;

    private String note;

    private List<Item> items;

    @Data
    public static class Item {

        private String recommendedType;

        private String level;

        private String title;

        private String desc;

        private List<String> accordingTo;
    }
}
