package edu.niit.rcyc.data.embedding;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

/**
 * 向量检索配置（rcyc.embedding.*）。切换 provider 会改变向量维度，切换后必须重建 ES 索引。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rcyc.embedding")
public class EmbeddingProperties {

    /** local：本地特征哈希向量（离线可用）；openai：OpenAI 兼容 /embeddings 接口。 */
    private String provider = "local";

    /** local 模式向量维度，必须与 ES 索引 dims 一致。 */
    private int dimensions = 256;

    private String baseUrl;

    private String apiKey;

    private String model = "BAAI/bge-m3";

    private int timeoutMs = 10000;
}
