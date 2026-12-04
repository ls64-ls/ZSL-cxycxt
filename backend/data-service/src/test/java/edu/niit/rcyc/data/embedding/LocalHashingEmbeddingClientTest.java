package edu.niit.rcyc.data.embedding;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 本地向量实现的确定性、归一化与语义相近性（支撑 AC-AI-03 语义检索）。
 */
class LocalHashingEmbeddingClientTest {

    private final LocalHashingEmbeddingClient client = new LocalHashingEmbeddingClient(properties());

    @Test
    void 相同文本生成相同向量() {
        float[] first = client.embed("Java 后端开发工程师 Spring Boot");
        float[] second = client.embed("Java 后端开发工程师 Spring Boot");
        assertEquals(first.length, second.length);
        for (int i = 0; i < first.length; i++) {
            assertEquals(first[i], second[i], 0.000001f);
        }
    }

    @Test
    void 非空文本向量已归一化() {
        float[] vector = client.embed("数据分析 Python SQL 可视化");
        double sum = 0.0;
        for (float value : vector) {
            sum += value * value;
        }
        assertEquals(1.0, Math.sqrt(sum), 0.0001);
    }

    @Test
    void 空文本返回零向量() {
        float[] vector = client.embed("  ");
        assertEquals(256, vector.length);
        for (float value : vector) {
            assertEquals(0.0f, value);
        }
    }

    @Test
    void 相近岗位相似度高于无关岗位() {
        float[] query = client.embed("Java 后端开发 Spring Boot 微服务");
        float[] similar = client.embed("Java 后端开发 Spring Cloud 微服务工程师");
        float[] unrelated = client.embed("财务 会计 出纳 报表");
        assertTrue(cosine(query, similar) > cosine(query, unrelated));
    }

    private double cosine(float[] left, float[] right) {
        double dot = 0.0;
        double leftNorm = 0.0;
        double rightNorm = 0.0;
        for (int i = 0; i < left.length; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private EmbeddingProperties properties() {
        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setDimensions(256);
        return properties;
    }
}
