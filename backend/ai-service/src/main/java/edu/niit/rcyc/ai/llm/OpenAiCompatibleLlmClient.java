package edu.niit.rcyc.ai.llm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.entity.LlmCallLog;
import edu.niit.rcyc.ai.entity.LlmModel;
import edu.niit.rcyc.ai.mapper.LlmCallLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * OpenAI 兼容接口调用：每次调用使用传入的模型配置（Base URL / API Key / 模型标识），
 * 配置来源为 llm_model 表，由 LlmProviderRouter 选取当前启用模型。
 */
@Slf4j
@Component
public class OpenAiCompatibleLlmClient {

    private static final String SUCCESS = "SUCCESS";
    private static final String FAILED = "FAILED";
    private static final String SYSTEM_PROMPT = "你是岗位需求分析助手。请从岗位描述中抽取技能(skills)、工具(tools)、"
            + "工程能力(abilities)。只返回 JSON，不要任何解释，格式为："
            + "{\"skills\":[],\"tools\":[],\"abilities\":[]}";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final LlmCallLogMapper llmCallLogMapper;

    public OpenAiCompatibleLlmClient(@Qualifier("llmRestTemplate") RestTemplate restTemplate,
                                     ObjectMapper objectMapper,
                                     LlmCallLogMapper llmCallLogMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.llmCallLogMapper = llmCallLogMapper;
    }

    public ExtractionPayload extract(String jobDescription, LlmModel model) {
        if (jobDescription == null || jobDescription.trim().isEmpty()) {
            throw new BizException(400, "岗位描述不能为空");
        }
        return execute(SYSTEM_PROMPT, jobDescription, model, new ContentHandler<ExtractionPayload>() {
            @Override
            public ExtractionPayload handle(String content) {
                return parsePayload(content);
            }
        });
    }

    /**
     * 通用对话调用：复用鉴权、日志与错误处理逻辑，供 AI 辅助能力使用。
     */
    public String chat(String systemPrompt, String userContent, LlmModel model) {
        return execute(systemPrompt, userContent, model, new ContentHandler<String>() {
            @Override
            public String handle(String content) {
                return content;
            }
        });
    }

    private <T> T execute(String systemPrompt, String userContent, LlmModel model,
                          ContentHandler<T> handler) {
        String requestId = UUID.randomUUID().toString().replace("-", "");
        long start = System.currentTimeMillis();
        try {
            CallOutcome outcome = perform(systemPrompt, userContent, model);
            T result = handler.handle(outcome.content);
            writeLog(requestId, model.getModelCode(), SUCCESS, elapsed(start),
                    outcome.promptTokens, outcome.completionTokens, null);
            return result;
        } catch (BizException e) {
            writeLog(requestId, model.getModelCode(), FAILED, elapsed(start), null, null, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("调用大模型失败, requestId={}", requestId, e);
            writeLog(requestId, model.getModelCode(), FAILED, elapsed(start), null, null, truncate(e.getMessage()));
            throw new BizException(502, "大模型调用失败");
        }
    }

    private CallOutcome perform(String systemPrompt, String userContent, LlmModel model) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String apiKey = model.getApiKey() == null ? null : model.getApiKey().trim();
        if (apiKey != null && !apiKey.isEmpty()) {
            headers.setBearerAuth(apiKey);
        }
        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<Map<String, Object>>(buildRequestBody(systemPrompt, userContent, model), headers);
        ResponseEntity<String> response =
                restTemplate.postForEntity(chatCompletionsUrl(model), entity, String.class);
        String responseBody = response.getBody();
        if (responseBody == null || responseBody.trim().isEmpty()) {
            throw new BizException(502, "大模型返回格式错误");
        }
        JsonNode root = readTree(responseBody);
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.isNull()) {
            throw new BizException(502, "大模型返回格式错误");
        }
        return new CallOutcome(contentNode.asText(), tokenValue(root, "prompt_tokens"),
                tokenValue(root, "completion_tokens"));
    }

    private Map<String, Object> buildRequestBody(String systemPrompt, String userContent, LlmModel model) {
        Map<String, Object> systemMessage = new LinkedHashMap<String, Object>();
        systemMessage.put("role", "system");
        systemMessage.put("content", systemPrompt);

        Map<String, Object> userMessage = new LinkedHashMap<String, Object>();
        userMessage.put("role", "user");
        userMessage.put("content", userContent);

        List<Map<String, Object>> messages = new ArrayList<Map<String, Object>>();
        messages.add(systemMessage);
        messages.add(userMessage);

        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("model", model.getModelCode());
        body.put("temperature", 0.1);
        body.put("messages", messages);
        return body;
    }

    private String chatCompletionsUrl(LlmModel model) {
        String baseUrl = model.getBaseUrl();
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new BizException(502, "模型未配置 API Base URL");
        }
        String normalized = baseUrl.trim();
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized + "/chat/completions";
    }

    private JsonNode readTree(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new BizException(502, "大模型返回格式错误");
        }
    }

    private ExtractionPayload parsePayload(String content) {
        String cleaned = stripCodeFence(content);
        try {
            LlmResult result = objectMapper.readValue(cleaned, LlmResult.class);
            return new ExtractionPayload(safeList(result.getSkills()), safeList(result.getTools()),
                    safeList(result.getAbilities()), content);
        } catch (Exception e) {
            throw new BizException(502, "大模型返回格式错误");
        }
    }

    private String stripCodeFence(String content) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```")) {
            int firstLineEnd = trimmed.indexOf('\n');
            if (firstLineEnd >= 0) {
                trimmed = trimmed.substring(firstLineEnd + 1);
            } else {
                trimmed = trimmed.substring(3);
                if (trimmed.toLowerCase(Locale.ROOT).startsWith("json")) {
                    trimmed = trimmed.substring(4);
                }
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private List<String> safeList(List<String> values) {
        return values == null ? Collections.<String>emptyList() : values;
    }

    private Integer tokenValue(JsonNode root, String field) {
        JsonNode node = root.path("usage").path(field);
        return node.isNumber() ? node.asInt() : null;
    }

    private int elapsed(long start) {
        return (int) (System.currentTimeMillis() - start);
    }

    private void writeLog(String requestId, String modelName, String status, int latencyMs,
                          Integer promptTokens, Integer completionTokens, String errorMessage) {
        try {
            LlmCallLog record = new LlmCallLog();
            record.setRequestId(requestId);
            record.setModelName(modelName);
            record.setPromptTokens(promptTokens);
            record.setCompletionTokens(completionTokens);
            record.setLatencyMs(latencyMs);
            record.setStatus(status);
            record.setErrorMessage(truncate(errorMessage));
            llmCallLogMapper.insert(record);
        } catch (Exception e) {
            log.error("写入大模型调用日志失败, requestId={}", requestId, e);
        }
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class LlmResult {

        private List<String> skills;

        private List<String> tools;

        private List<String> abilities;

        public List<String> getSkills() {
            return skills;
        }

        public void setSkills(List<String> skills) {
            this.skills = skills;
        }

        public List<String> getTools() {
            return tools;
        }

        public void setTools(List<String> tools) {
            this.tools = tools;
        }

        public List<String> getAbilities() {
            return abilities;
        }

        public void setAbilities(List<String> abilities) {
            this.abilities = abilities;
        }
    }

    private interface ContentHandler<T> {

        T handle(String content);
    }

    private static class CallOutcome {

        private final String content;

        private final Integer promptTokens;

        private final Integer completionTokens;

        CallOutcome(String content, Integer promptTokens, Integer completionTokens) {
            this.content = content;
            this.promptTokens = promptTokens;
            this.completionTokens = completionTokens;
        }
    }
}
