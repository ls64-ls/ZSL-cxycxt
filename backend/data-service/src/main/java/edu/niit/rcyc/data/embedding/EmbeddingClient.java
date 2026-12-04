package edu.niit.rcyc.data.embedding;

/**
 * 文本向量化客户端：屏蔽本地算法与外部嵌入模型差异，支持平滑切换。
 */
public interface EmbeddingClient {

    /**
     * 将文本转为 L2 归一化向量。
     */
    float[] embed(String text);

    String provider();

    int dimensions();
}
