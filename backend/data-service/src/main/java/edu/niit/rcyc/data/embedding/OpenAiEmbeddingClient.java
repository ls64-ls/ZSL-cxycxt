package edu.niit.rcyc.data.embedding;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.PostConstruct;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.common.BizException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * OpenAI 兼容嵌入接口（/embeddings）。dims 由接口返回决定，必须与 rcyc.embedding.dimensions 一致。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "rcyc.embedding.provider", havingValue = "openai")
public class OpenAiEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiEmbeddingClient.class);

    private final EmbeddingProperties properties;

    private final ObjectMapper objectMapper;

    private RestTemplate restTemplate;

    @PostConstruct
    public void init() {
        if (properties.getApiKey() == null || properties.getApiKey().trim().isEmpty()) {
            throw new IllegalStateException("rcyc.embedding.api-key 未配置，无法启用 openai 向量实现");
        }
        if (properties.getBaseUrl() == null || properties.getBaseUrl().trim().isEmpty()) {
            throw new IllegalStateException("rcyc.embedding.base-url 未配置，无法启用 openai 向量实现");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(properties.getTimeoutMs());
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public float[] embed(String text) {
        String content = text == null ? "" : text.trim();
        if (content.isEmpty()) {
            return new float[properties.getDimensions()];
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(properties.getApiKey());
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("model", properties.getModel());
        body.put("input", content);
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    embeddingsUrl(), new HttpEntity<Map<String, Object>>(body, headers), String.class);
            JsonNode embedding = objectMapper.readTree(response.getBody()).path("data").path(0).path("embedding");
            if (!embedding.isArray() || embedding.size() == 0) {
                throw new BizException(502, "嵌入接口返回格式错误");
            }
            if (embedding.size() != properties.getDimensions()) {
                throw new BizException(502, "嵌入维度不匹配: 期望 " + properties.getDimensions()
                        + "，实际 " + embedding.size() + "，请修改 rcyc.embedding.dimensions 并重建索引");
            }
            List<Float> values = new ArrayList<Float>(embedding.size());
            for (JsonNode node : embedding) {
                values.add((float) node.asDouble());
            }
            return toArray(values);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用嵌入接口失败", e);
            throw new BizException(502, "调用嵌入接口失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String provider() {
        return "openai";
    }

    @Override
    public int dimensions() {
        return properties.getDimensions();
    }

    private String embeddingsUrl() {
        String baseUrl = properties.getBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/embeddings";
    }

    private float[] toArray(List<Float> values) {
        float[] vector = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            vector[i] = values.get(i);
        }
        return vector;
    }
}
