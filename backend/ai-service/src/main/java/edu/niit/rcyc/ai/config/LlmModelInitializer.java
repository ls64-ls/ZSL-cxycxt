package edu.niit.rcyc.ai.config;

import edu.niit.rcyc.ai.entity.LlmModel;
import edu.niit.rcyc.ai.mapper.LlmModelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时幂等创建 llm_model 表；空表时用 application.yml 的既有配置播种一条当前模型，
 * 保证升级后无需手工执行 SQL 即可得到可用的模型配置。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LlmModelInitializer implements ApplicationRunner {

    private static final String CREATE_TABLE_SQL = "CREATE TABLE IF NOT EXISTS llm_model ("
            + "id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',"
            + "model_name VARCHAR(100) NOT NULL COMMENT '展示名称',"
            + "model_code VARCHAR(100) NOT NULL COMMENT 'API 模型标识',"
            + "provider VARCHAR(100) NOT NULL DEFAULT '自定义' COMMENT '服务商',"
            + "access_type VARCHAR(32) NOT NULL DEFAULT 'API' COMMENT '接入方式',"
            + "base_url VARCHAR(255) NOT NULL COMMENT 'API Base URL',"
            + "api_key VARCHAR(255) DEFAULT NULL COMMENT 'API Key',"
            + "status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',"
            + "is_current TINYINT NOT NULL DEFAULT 0 COMMENT '1当前使用',"
            + "remark VARCHAR(255) DEFAULT NULL COMMENT '备注',"
            + "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,"
            + "PRIMARY KEY (id)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大模型接入配置'";

    private final JdbcTemplate jdbcTemplate;
    private final LlmModelMapper llmModelMapper;
    private final LlmProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute(CREATE_TABLE_SQL);
        Long count = llmModelMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        if (isBlank(properties.getBaseUrl()) || isBlank(properties.getApiKey()) || isBlank(properties.getModel())) {
            log.warn("llm_model 为空且 rcyc.ai.llm 未完整配置，跳过大模型配置播种");
            return;
        }
        LlmModel model = new LlmModel();
        model.setModelName("DeepSeek Chat");
        model.setModelCode(properties.getModel().trim());
        model.setProvider("DeepSeek");
        model.setAccessType("API");
        model.setBaseUrl(properties.getBaseUrl().trim());
        model.setApiKey(properties.getApiKey().trim());
        model.setStatus(1);
        model.setIsCurrent(1);
        model.setRemark("由 application.yml 初始化");
        llmModelMapper.insert(model);
        log.info("已播种大模型配置: model={}, provider=DeepSeek", model.getModelCode());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
