package edu.niit.rcyc.ai.assist;

import java.util.Locale;

/**
 * AI 辅助能力共用的 JSON 文本处理工具。
 */
final class AssistJson {

    private AssistJson() {
    }

    static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 去掉大模型常见的 ```json ... ``` 代码围栏，保证后续 JSON 解析可用。
     */
    static String stripCodeFence(String content) {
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
}
