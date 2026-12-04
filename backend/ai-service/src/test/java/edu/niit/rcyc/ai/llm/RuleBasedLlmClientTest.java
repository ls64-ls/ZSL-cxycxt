package edu.niit.rcyc.ai.llm;

import java.util.Arrays;

import edu.niit.rcyc.ai.common.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleBasedLlmClientTest {

    private final RuleBasedLlmClient client = new RuleBasedLlmClient();

    @Test
    @DisplayName("AC-AI-01 按技能/工具/工程能力三类归类标签")
    void acAi01ClassifiesSkillsToolsAndAbilities() {
        ExtractionPayload payload = client.extract("岗位要求：Java Spring Boot Docker 微服务 大模型");

        assertTrue(payload.getSkills().containsAll(Arrays.asList("Java", "Spring Boot")));
        assertTrue(payload.getTools().contains("Docker"));
        assertEquals(Arrays.asList("微服务", "大模型"), payload.getAbilities());
        assertFalse(payload.getSkills().contains("微服务"));
        assertFalse(payload.getSkills().contains("大模型"));
        assertEquals("rule-dictionary-v1", client.modelName());
        assertEquals("rule", client.provider());
    }

    @Test
    @DisplayName("AC-AI-01 重复关键词去重")
    void acAi01DeduplicatesRepeatedKeywords() {
        ExtractionPayload payload = client.extract("Java java JAVA Spring Boot spring boot");

        assertEquals(1L, payload.getSkills().stream().filter("Java"::equals).count());
        assertEquals(1L, payload.getSkills().stream().filter("Spring Boot"::equals).count());
    }

    @Test
    @DisplayName("AC-AI-01 空岗位描述抛业务异常")
    void acAi01RejectsBlankJobDescription() {
        BizException blankException = assertThrows(BizException.class, () -> client.extract("   "));
        assertEquals(400, blankException.getCode());
        assertEquals("岗位描述不能为空", blankException.getMessage());

        BizException nullException = assertThrows(BizException.class, () -> client.extract(null));
        assertEquals(400, nullException.getCode());
    }
}
