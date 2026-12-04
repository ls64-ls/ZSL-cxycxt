package edu.niit.rcyc.ai.llm;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.niit.rcyc.ai.entity.LlmModel;
import edu.niit.rcyc.ai.mapper.LlmModelMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 大模型接入路由器：每次抽取读取 llm_model 中 status=1 且 is_current=1 的模型，
 * 用其 Base URL / API Key / 模型标识调用 OpenAI 兼容接口；无可用模型时回退本地规则引擎。
 */
@Slf4j
@Primary
@Component
public class LlmProviderRouter implements LlmClient {

    private static final String RULE_PROVIDER = "rule";

    private final RuleBasedLlmClient ruleClient;
    private final OpenAiCompatibleLlmClient openAiClient;
    private final LlmModelMapper llmModelMapper;

    public LlmProviderRouter(RuleBasedLlmClient ruleClient,
                             OpenAiCompatibleLlmClient openAiClient,
                             LlmModelMapper llmModelMapper) {
        this.ruleClient = ruleClient;
        this.openAiClient = openAiClient;
        this.llmModelMapper = llmModelMapper;
    }

    @Override
    public String provider() {
        return currentModelOrNull() == null ? RULE_PROVIDER : "openai";
    }

    @Override
    public String modelName() {
        LlmModel model = currentModelOrNull();
        return model == null ? ruleClient.modelName() : model.getModelCode();
    }

    @Override
    public ExtractionPayload extract(String jobDescription) {
        LlmModel model = currentModelOrNull();
        if (model == null) {
            log.debug("无可用大模型配置，回退本地规则引擎");
            return ruleClient.extract(jobDescription);
        }
        return openAiClient.extract(jobDescription, model);
    }

    /**
     * 通用对话：有当前模型则调用，无模型返回 null；模型调用异常向上抛出。
     */
    public String chat(String systemPrompt, String userContent) {
        LlmModel model = currentModelOrNull();
        if (model == null) {
            return null;
        }
        return openAiClient.chat(systemPrompt, userContent, model);
    }

    public LlmModel currentModelOrNull() {
        return llmModelMapper.selectOne(new LambdaQueryWrapper<LlmModel>()
                .eq(LlmModel::getStatus, 1)
                .eq(LlmModel::getIsCurrent, 1)
                .orderByDesc(LlmModel::getId)
                .last("LIMIT 1"));
    }
}
