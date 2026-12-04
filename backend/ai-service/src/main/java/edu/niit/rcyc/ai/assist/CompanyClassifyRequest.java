package edu.niit.rcyc.ai.assist;

import java.util.List;

import lombok.Data;

/**
 * 公司行业属性识别请求。
 */
// Implements: [AC-AI-06]
@Data
public class CompanyClassifyRequest {

    private List<CompanyItem> companies;

    @Data
    public static class CompanyItem {

        private String id;

        private String companyName;
    }
}
