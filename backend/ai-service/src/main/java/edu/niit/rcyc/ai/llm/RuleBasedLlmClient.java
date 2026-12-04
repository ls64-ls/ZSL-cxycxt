package edu.niit.rcyc.ai.llm;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.common.BizException;
import org.springframework.stereotype.Component;

@Component
public class RuleBasedLlmClient implements LlmClient {

    private static final String DICTIONARY_PATH = "skill-dictionary.json";
    private static final int MAX_LABELS = 20;

    private final Dictionary dictionary;

    public RuleBasedLlmClient() {
        this(loadDictionary());
    }

    RuleBasedLlmClient(Dictionary dictionary) {
        this.dictionary = dictionary;
    }

    @Override
    public String provider() {
        return "rule";
    }

    @Override
    public String modelName() {
        return "rule-dictionary-v1";
    }

    @Override
    public ExtractionPayload extract(String jobDescription) {
        if (jobDescription == null || jobDescription.trim().isEmpty()) {
            throw new BizException(400, "岗位描述不能为空");
        }
        String text = jobDescription.toLowerCase(Locale.ROOT);
        return new ExtractionPayload(
                match(dictionary.getSkills(), text),
                match(dictionary.getTools(), text),
                match(dictionary.getAbilities(), text),
                "rule-dictionary-match");
    }

    private List<String> match(List<String> candidates, String text) {
        List<String> matched = new ArrayList<String>();
        if (candidates == null) {
            return matched;
        }
        for (String candidate : candidates) {
            if (candidate == null || candidate.trim().isEmpty()) {
                continue;
            }
            if (text.contains(candidate.toLowerCase(Locale.ROOT)) && !matched.contains(candidate)) {
                matched.add(candidate);
                if (matched.size() >= MAX_LABELS) {
                    break;
                }
            }
        }
        return matched;
    }

    private static Dictionary loadDictionary() {
        InputStream stream = RuleBasedLlmClient.class.getClassLoader().getResourceAsStream(DICTIONARY_PATH);
        if (stream == null) {
            throw new IllegalStateException("未找到标签字典: " + DICTIONARY_PATH);
        }
        try (InputStream input = stream) {
            return new ObjectMapper().readValue(input, Dictionary.class);
        } catch (IOException e) {
            throw new IllegalStateException("加载标签字典失败: " + DICTIONARY_PATH, e);
        }
    }

    static class Dictionary {

        private List<String> skills = new ArrayList<String>();

        private List<String> tools = new ArrayList<String>();

        private List<String> abilities = new ArrayList<String>();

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
}
