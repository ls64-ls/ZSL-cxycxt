package edu.niit.rcyc.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
@ConfigurationProperties(prefix = "rcyc.ai.llm")
public class LlmProperties {

    private String baseUrl;
    private String apiKey;
    private String model = "qwen-plus";
    private int timeoutMs = 30000;
}
