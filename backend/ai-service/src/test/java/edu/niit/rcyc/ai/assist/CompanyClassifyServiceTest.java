package edu.niit.rcyc.ai.assist;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompanyClassifyServiceTest {

    private final CompanyClassifyService service = new CompanyClassifyService(null, new ObjectMapper());

    @Test
    @DisplayName("AC-AI-06 软件/数据类公司 aiFlag=1")
    void acAi06ItCompanyFlaggedAsOne() {
        CompanyClassifyResponse response = service.classify(request(
                company("1", "云智慧科技有限公司"),
                company("2", "星海数据服务有限公司")));

        assertEquals(2, response.getItems().size());
        assertEquals(Integer.valueOf(1), response.getItems().get(0).getAiFlag());
        assertEquals(Integer.valueOf(1), response.getItems().get(1).getAiFlag());
    }

    @Test
    @DisplayName("AC-AI-06 非信息技术公司 aiFlag=0")
    void acAi06NonItCompanyFlaggedAsZero() {
        CompanyClassifyResponse response = service.classify(request(
                company("1", "老王餐饮管理有限公司"),
                company("2", "幸福花店")));

        assertEquals(2, response.getItems().size());
        assertEquals(Integer.valueOf(0), response.getItems().get(0).getAiFlag());
        assertEquals(Integer.valueOf(0), response.getItems().get(1).getAiFlag());
    }

    @Test
    @DisplayName("AC-AI-06 无可用模型时按规则回退且条目齐全")
    void acAi06FallbackToRuleKeepsAllItems() {
        CompanyClassifyResponse response = service.classify(request(
                company("1", "微步在线"),
                company("2", "老王餐饮管理有限公司")));

        assertEquals("rule", response.getProvider());
        assertTrue(response.isFallback());
        assertNotNull(response.getNote());
        assertEquals(2, response.getItems().size());
        assertEquals("1", response.getItems().get(0).getId());
        assertEquals("微步在线", response.getItems().get(0).getCompanyName());
        assertEquals("2", response.getItems().get(1).getId());
        assertEquals("老王餐饮管理有限公司", response.getItems().get(1).getCompanyName());
    }

    private CompanyClassifyRequest request(CompanyClassifyRequest.CompanyItem... items) {
        CompanyClassifyRequest request = new CompanyClassifyRequest();
        List<CompanyClassifyRequest.CompanyItem> companies =
                new ArrayList<CompanyClassifyRequest.CompanyItem>();
        for (CompanyClassifyRequest.CompanyItem item : items) {
            companies.add(item);
        }
        request.setCompanies(companies);
        return request;
    }

    private CompanyClassifyRequest.CompanyItem company(String id, String companyName) {
        CompanyClassifyRequest.CompanyItem item = new CompanyClassifyRequest.CompanyItem();
        item.setId(id);
        item.setCompanyName(companyName);
        return item;
    }
}
