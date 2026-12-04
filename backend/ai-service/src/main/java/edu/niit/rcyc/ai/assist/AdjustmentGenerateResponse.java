package edu.niit.rcyc.ai.assist;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 专业调整建议生成响应。
 */
// Implements: [AC-AI-08]
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdjustmentGenerateResponse {

    private String provider;

    private String model;

    private boolean fallback;

    private String note;

    private List<AdjustmentItem> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdjustmentItem {

        private String recommendedType;

        private String level;

        private String title;

        private String desc;

        private List<String> accordingTo;
    }
}
