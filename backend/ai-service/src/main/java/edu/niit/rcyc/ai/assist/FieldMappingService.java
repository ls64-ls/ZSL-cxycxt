package edu.niit.rcyc.ai.assist;

import java.util.ArrayList;
import java.util.HashMap;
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
 * 导入文件表头字段映射：完全匹配 → 别名/包含规则 → 大模型语义匹配 → 待确认。
 */
// Implements: [AC-AI-07]
@Slf4j
@Service
public class FieldMappingService {

    static final String PROVIDER_RULE = "rule";
    static final String MODEL_RULE = "rule-alias-v1";

    private static final String SYSTEM_PROMPT =
            "你是字段映射专家。给定标准字段字典（fieldKey 到中文名）和外部文件表头，为每个表头选择最匹配的 fieldKey。"
                    + "只返回 JSON 数组，元素包含 mappingField 与 fieldKey；fieldKey 必须来自字典，"
                    + "无法匹配时 fieldKey 留空，禁止编造字段。不要任何解释。";

    private static final String[][] SYNONYM_GROUPS = {
            {"企业", "公司"},
            {"薪资", "薪酬", "工资", "月薪", "年薪"},
            {"岗位", "职位"},
            {"学历", "学位"},
            {"经验", "工作年限", "年限"},
            {"地点", "地区", "城市"},
            {"专业", "学科"},
            {"技能", "技术"},
            {"人数", "招聘人数", "需求人数"},
            {"描述", "简介", "职责"},
            {"行业", "领域"},
            {"性质", "类别", "类型"},
            {"规模"}
    };

    private final LlmProviderRouter llmProviderRouter;

    private final ObjectMapper objectMapper;

    public FieldMappingService(LlmProviderRouter llmProviderRouter, ObjectMapper objectMapper) {
        this.llmProviderRouter = llmProviderRouter;
        this.objectMapper = objectMapper;
    }

    public FieldMappingResponse map(FieldMappingRequest request) {
        Map<String, String> databaseFields = request == null ? null : request.getDatabaseFields();
        List<String> headers = request == null ? null : request.getHeaders();
        if (databaseFields == null || databaseFields.isEmpty()) {
            throw new BizException(400, "字段字典不能为空");
        }
        if (headers == null || headers.isEmpty()) {
            throw new BizException(400, "表头列表不能为空");
        }

        List<FieldMappingResponse.FieldMappingItem> items =
                new ArrayList<FieldMappingResponse.FieldMappingItem>();
        List<Integer> pendingIndexes = new ArrayList<Integer>();
        for (String header : headers) {
            FieldMappingResponse.FieldMappingItem item = matchByRule(header, databaseFields);
            items.add(item);
            if ("待映射".equals(item.getStatus())) {
                pendingIndexes.add(items.size() - 1);
            }
        }

        String provider = PROVIDER_RULE;
        String model = MODEL_RULE;
        boolean fallback = false;
        String note = null;

        if (pendingIndexes.isEmpty()) {
            note = "全部表头由规则匹配";
        } else if (llmProviderRouter == null) {
            fallback = true;
            note = "未配置大模型，未匹配表头标记待映射";
        } else {
            String content = null;
            try {
                content = llmProviderRouter.chat(SYSTEM_PROMPT, buildUserPrompt(databaseFields, headers));
            } catch (Exception e) {
                log.warn("大模型字段映射失败，未匹配表头保持待映射: {}", e.getMessage());
                fallback = true;
                note = "大模型调用失败，未匹配表头标记待映射";
            }
            if (note == null && AssistJson.isBlank(content)) {
                fallback = true;
                note = "无可用大模型配置，未匹配表头标记待映射";
            }
            if (note == null) {
                try {
                    Map<String, String> modelMapping = parseModelMapping(content);
                    int downgraded = applyModelMapping(items, modelMapping, databaseFields, pendingIndexes);
                    provider = llmProviderRouter.provider();
                    model = llmProviderRouter.modelName();
                    note = downgraded > 0 ? "部分表头模型返回字段不在字典，已降级待映射" : "";
                } catch (Exception e) {
                    log.warn("大模型字段映射返回不合法，未匹配表头保持待映射: {}", e.getMessage());
                    fallback = true;
                    note = "大模型返回内容不合法，未匹配表头标记待映射";
                }
            }
        }
        return new FieldMappingResponse(provider, model, fallback, note, items);
    }

    // Implements: [AC-AI-07] 完全匹配 → 别名/包含规则 → 待确认
    private FieldMappingResponse.FieldMappingItem matchByRule(String header, Map<String, String> databaseFields) {
        String mappingField = header == null ? "" : header.trim();
        if (mappingField.isEmpty()) {
            return pending(header);
        }
        String canonicalHeader = canonical(mappingField);
        Map.Entry<String, String> bestEntry = null;
        int bestScore = 0;
        for (Map.Entry<String, String> entry : databaseFields.entrySet()) {
            String fieldValue = entry.getValue();
            if (AssistJson.isBlank(fieldValue)) {
                continue;
            }
            if (fieldValue.trim().equals(mappingField)) {
                return mapped(header, entry.getKey(), fieldValue, "完全匹配", "100%", "已映射");
            }
            String canonicalValue = canonical(fieldValue);
            int score = 0;
            if (!canonicalHeader.isEmpty() && canonicalHeader.equals(canonicalValue)) {
                score = 3;
            } else if (canonicalHeader.length() >= 2 && canonicalValue.length() >= 2
                    && (canonicalHeader.contains(canonicalValue) || canonicalValue.contains(canonicalHeader))) {
                score = 2;
            }
            if (score > bestScore) {
                bestScore = score;
                bestEntry = entry;
            }
        }
        if (bestEntry != null && bestScore >= 2) {
            return mapped(header, bestEntry.getKey(), bestEntry.getValue(), "AI 语义匹配", "80%", "已映射");
        }
        return pending(header);
    }

    private int applyModelMapping(List<FieldMappingResponse.FieldMappingItem> items,
                                  Map<String, String> modelMapping,
                                  Map<String, String> databaseFields,
                                  List<Integer> pendingIndexes) {
        int downgraded = 0;
        for (Integer index : pendingIndexes) {
            FieldMappingResponse.FieldMappingItem item = items.get(index);
            String fieldKey = modelMapping.get(item.getMappingField());
            if (AssistJson.isBlank(fieldKey)) {
                continue;
            }
            if (databaseFields.containsKey(fieldKey)) {
                item.setFieldKey(fieldKey);
                item.setFieldValue(databaseFields.get(fieldKey));
                item.setMatchType("AI 语义匹配");
                item.setLevel("92%");
                item.setStatus("已映射");
            } else {
                // 禁止输出字典外字段编码，直接降级为待映射
                downgraded++;
                item.setFieldKey(null);
                item.setFieldValue(null);
                item.setMatchType("待确认");
                item.setLevel("-");
                item.setStatus("待映射");
            }
        }
        return downgraded;
    }

    private Map<String, String> parseModelMapping(String content) {
        JsonNode root;
        try {
            root = objectMapper.readTree(AssistJson.stripCodeFence(content));
        } catch (Exception e) {
            throw new BizException(502, "大模型返回格式错误");
        }
        if (root == null || !root.isArray()) {
            throw new BizException(502, "大模型返回格式错误");
        }
        Map<String, String> mapping = new HashMap<String, String>();
        for (JsonNode node : root) {
            String mappingField = text(node, "mappingField");
            if (AssistJson.isBlank(mappingField)) {
                continue;
            }
            mapping.put(mappingField.trim(), text(node, "fieldKey"));
        }
        return mapping;
    }

    private String buildUserPrompt(Map<String, String> databaseFields, List<String> headers) {
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("databaseFields", databaseFields);
        payload.put("headers", headers);
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new BizException(502, "构造大模型请求失败");
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.asText();
    }

    private static FieldMappingResponse.FieldMappingItem mapped(String header, String fieldKey, String fieldValue,
                                                                String matchType, String level, String status) {
        return new FieldMappingResponse.FieldMappingItem(header, fieldKey, fieldValue, matchType, level, status);
    }

    private static FieldMappingResponse.FieldMappingItem pending(String header) {
        return new FieldMappingResponse.FieldMappingItem(header, null, null, "待确认", "-", "待映射");
    }

    // Implements: [AC-AI-07] 别名归一化：处理常见同义表头，便于识别包含关系
    static String canonical(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        value = value.replaceAll("[\\s（）()【】\\[\\]：:/\\\\_\\-]", "");
        for (String[] group : SYNONYM_GROUPS) {
            String representative = group[0];
            for (int i = 1; i < group.length; i++) {
                value = value.replace(group[i], representative);
            }
        }
        return value;
    }
}
