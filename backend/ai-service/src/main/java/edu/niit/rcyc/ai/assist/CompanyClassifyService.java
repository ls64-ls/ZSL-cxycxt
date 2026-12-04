package edu.niit.rcyc.ai.assist;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.llm.LlmProviderRouter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 公司行业属性识别：优先调用大模型，模型不可用或结果不合法时回退关键词规则。
 */
// Implements: [AC-AI-06]
@Slf4j
@Service
public class CompanyClassifyService {

    static final String PROVIDER_RULE = "rule";
    static final String MODEL_RULE = "rule-keyword-v1";

    private static final String SYSTEM_PROMPT =
            "你是企业行业属性识别助手。判断每家公司是否属于【企业软件、数据服务、人工智能、云计算】相关企业，"
                    + "符合 aiFlag=1，否则 0。只返回 JSON 数组，不要任何解释，元素格式为"
                    + "{\"id\":\"\",\"companyName\":\"\",\"aiFlag\":1}，保留输入 id 与 companyName，aiFlag 为数字。";

    private static final String[] AI_KEYWORDS = {
            "软件", "信息", "数据", "智能", "人工智能", "云", "科技", "网络", "计算", "大数据",
            "算法", "IT", "数字", "自动化", "互联", "电子"
    };

    private final LlmProviderRouter llmProviderRouter;

    private final ObjectMapper objectMapper;

    public CompanyClassifyService(LlmProviderRouter llmProviderRouter, ObjectMapper objectMapper) {
        this.llmProviderRouter = llmProviderRouter;
        this.objectMapper = objectMapper;
    }

    public CompanyClassifyResponse classify(CompanyClassifyRequest request) {
        List<CompanyClassifyRequest.CompanyItem> companies = request == null ? null : request.getCompanies();
        if (companies == null || companies.isEmpty()) {
            throw new BizException(400, "公司列表不能为空");
        }

        List<CompanyClassifyResponse.CompanyClassifyItem> ruleItems = classifyByRules(companies);

        if (llmProviderRouter == null) {
            return fallback(ruleItems, "未配置大模型，使用关键词规则识别");
        }

        String content;
        try {
            content = llmProviderRouter.chat(SYSTEM_PROMPT, buildUserPrompt(companies));
        } catch (Exception e) {
            log.warn("大模型识别公司行业属性失败，已回退关键词规则: {}", e.getMessage());
            return fallback(ruleItems, "大模型调用失败，已回退关键词规则");
        }
        if (AssistJson.isBlank(content)) {
            return fallback(ruleItems, "无可用大模型配置，使用关键词规则识别");
        }

        Map<String, Integer> modelFlags;
        try {
            modelFlags = parseModelFlags(content);
        } catch (Exception e) {
            log.warn("大模型返回内容不合法，已回退关键词规则: {}", e.getMessage());
            return fallback(ruleItems, "大模型返回内容不合法，已回退关键词规则");
        }

        List<CompanyClassifyResponse.CompanyClassifyItem> items =
                new ArrayList<CompanyClassifyResponse.CompanyClassifyItem>();
        int missing = 0;
        for (int i = 0; i < companies.size(); i++) {
            CompanyClassifyRequest.CompanyItem company = companies.get(i);
            Integer aiFlag = company.getId() == null ? null : modelFlags.get(company.getId());
            if (aiFlag == null) {
                missing++;
                aiFlag = ruleItems.get(i).getAiFlag();
            }
            items.add(new CompanyClassifyResponse.CompanyClassifyItem(
                    company.getId(), company.getCompanyName(), aiFlag));
        }
        String note = missing > 0 ? "模型结果缺失 " + missing + " 项，已用关键词规则补齐" : "";
        return new CompanyClassifyResponse(llmProviderRouter.provider(), llmProviderRouter.modelName(),
                false, note, items);
    }

    // Implements: [AC-AI-06] 关键词规则：命中任一行业关键词即视为 AI/信息类企业
    static List<CompanyClassifyResponse.CompanyClassifyItem> classifyByRules(
            List<CompanyClassifyRequest.CompanyItem> companies) {
        List<CompanyClassifyResponse.CompanyClassifyItem> items =
                new ArrayList<CompanyClassifyResponse.CompanyClassifyItem>();
        for (CompanyClassifyRequest.CompanyItem company : companies) {
            int aiFlag = company != null && isAiCompany(company.getCompanyName()) ? 1 : 0;
            items.add(new CompanyClassifyResponse.CompanyClassifyItem(
                    company == null ? null : company.getId(),
                    company == null ? null : company.getCompanyName(),
                    aiFlag));
        }
        return items;
    }

    static boolean isAiCompany(String companyName) {
        if (AssistJson.isBlank(companyName)) {
            return false;
        }
        String upper = companyName.toUpperCase(Locale.ROOT);
        String lower = companyName.toLowerCase(Locale.ROOT);
        for (String keyword : AI_KEYWORDS) {
            if ("IT".equals(keyword)) {
                if (upper.contains("IT")) {
                    return true;
                }
            } else if (lower.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Integer> parseModelFlags(String content) {
        JsonNode root;
        try {
            root = objectMapper.readTree(AssistJson.stripCodeFence(content));
        } catch (Exception e) {
            throw new BizException(502, "大模型返回格式错误");
        }
        if (root == null || !root.isArray()) {
            throw new BizException(502, "大模型返回格式错误");
        }
        Map<String, Integer> flags = new HashMap<String, Integer>();
        for (JsonNode node : root) {
            JsonNode idNode = node.path("id");
            JsonNode flagNode = node.path("aiFlag");
            if (idNode.isMissingNode() || idNode.isNull() || AssistJson.isBlank(idNode.asText())
                    || !flagNode.isNumber()) {
                throw new BizException(502, "大模型返回格式错误");
            }
            int aiFlag = flagNode.asInt();
            if (aiFlag != 0 && aiFlag != 1) {
                throw new BizException(502, "大模型返回格式错误");
            }
            flags.put(idNode.asText(), aiFlag);
        }
        return flags;
    }

    private String buildUserPrompt(List<CompanyClassifyRequest.CompanyItem> companies) {
        List<Map<String, String>> payload = new ArrayList<Map<String, String>>();
        for (CompanyClassifyRequest.CompanyItem company : companies) {
            Map<String, String> item = new LinkedHashMap<String, String>();
            item.put("id", company == null ? null : company.getId());
            item.put("companyName", company == null ? null : company.getCompanyName());
            payload.add(item);
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new BizException(502, "构造大模型请求失败");
        }
    }

    private CompanyClassifyResponse fallback(
            List<CompanyClassifyResponse.CompanyClassifyItem> items, String note) {
        return new CompanyClassifyResponse(PROVIDER_RULE, MODEL_RULE, true, note, items);
    }
}
