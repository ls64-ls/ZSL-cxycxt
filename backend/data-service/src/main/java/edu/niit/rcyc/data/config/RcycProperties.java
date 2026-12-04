package edu.niit.rcyc.data.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 绑定 rcyc.* 自定义配置。rcyc.import.dir 由 @Value 读取（import 为 Java 关键字，无法作为字段名）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "rcyc")
public class RcycProperties {

    private Mq mq = new Mq();

    private Internal internal = new Internal();

    @Data
    public static class Mq {

        private boolean enabled = true;

        private String importTopic = "job-data-import-topic";

        private String extractTopic = "job-extract-topic";
    }

    @Data
    public static class Internal {

        private String token = "rcyc-internal-2024";
    }
}
