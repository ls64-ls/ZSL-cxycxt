package edu.niit.rcyc.data.embedding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 本地特征哈希向量：中文二元组 + 英文/数字词元，离线可用、结果确定，作为默认向量实现。
 * 仅用于语义相似检索的向量化，不依赖外部模型；切换 openai 后需重建索引。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "rcyc.embedding.provider", havingValue = "local", matchIfMissing = true)
public class LocalHashingEmbeddingClient implements EmbeddingClient {

    private static final int CJK_MIN = 0x4E00;

    private static final int CJK_MAX = 0x9FFF;

    private final EmbeddingProperties properties;

    @Override
    public float[] embed(String text) {
        int dims = properties.getDimensions();
        float[] vector = new float[dims];
        for (String feature : features(text)) {
            int hash = fnv1a(feature);
            int index = (hash & 0x7FFFFFFF) % dims;
            float sign = (hash >>> 31) == 0 ? 1.0f : -1.0f;
            vector[index] += sign;
        }
        return normalize(vector);
    }

    @Override
    public String provider() {
        return "local";
    }

    @Override
    public int dimensions() {
        return properties.getDimensions();
    }

    private List<String> features(String text) {
        List<String> result = new ArrayList<String>();
        if (text == null || text.trim().isEmpty()) {
            return result;
        }
        String value = text.toLowerCase(Locale.ROOT);
        StringBuilder word = new StringBuilder();
        StringBuilder cjk = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (isCjk(ch)) {
                flushWord(word, result);
                cjk.append(ch);
                if (cjk.length() >= 2) {
                    result.add("c:" + cjk.substring(cjk.length() - 2));
                }
            } else {
                flushCjk(cjk, result);
                if (Character.isLetterOrDigit(ch)) {
                    word.append(ch);
                } else {
                    flushWord(word, result);
                }
            }
        }
        flushWord(word, result);
        flushCjk(cjk, result);
        return result;
    }

    private void flushWord(StringBuilder word, List<String> result) {
        if (word.length() >= 2) {
            result.add("w:" + word.toString());
        }
        word.setLength(0);
    }

    private void flushCjk(StringBuilder cjk, List<String> result) {
        if (cjk.length() == 1) {
            result.add("u:" + cjk.toString());
        }
        cjk.setLength(0);
    }

    private boolean isCjk(char ch) {
        return ch >= CJK_MIN && ch <= CJK_MAX;
    }

    private int fnv1a(String value) {
        int hash = 0x811C9DC5;
        for (int i = 0; i < value.length(); i++) {
            hash ^= value.charAt(i);
            hash *= 0x01000193;
        }
        return hash;
    }

    private float[] normalize(float[] vector) {
        double sum = 0.0;
        for (float v : vector) {
            sum += v * v;
        }
        if (sum == 0.0) {
            return vector;
        }
        double norm = Math.sqrt(sum);
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (float) (vector[i] / norm);
        }
        return vector;
    }
}
