package edu.niit.rcyc.ai.assist;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 公司行业属性识别响应。
 */
// Implements: [AC-AI-06]
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyClassifyResponse {

    private String provider;

    private String model;

    private boolean fallback;

    private String note;

    private List<CompanyClassifyItem> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompanyClassifyItem {

        private String id;

        private String companyName;

        private Integer aiFlag;
    }
}
