package edu.niit.rcyc.data.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.config.RcycProperties;
import edu.niit.rcyc.data.dto.ImportMessage;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ImportMessageProducer {

    private static final Logger log = LoggerFactory.getLogger(ImportMessageProducer.class);

    private final RocketMQTemplate rocketMQTemplate;

    private final RcycProperties properties;

    private final ObjectMapper objectMapper;

    public ImportMessageProducer(RocketMQTemplate rocketMQTemplate,
                                 RcycProperties properties,
                                 ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void send(ImportMessage message) {
        String topic = properties.getMq().getImportTopic();
        try {
            String payload = objectMapper.writeValueAsString(message);
            rocketMQTemplate.syncSend(topic, payload);
            log.info("导入任务消息已发送: topic={}, taskId={}", topic, message.getTaskId());
        } catch (Exception e) {
            log.error("导入任务消息发送失败: topic={}, taskId={}", topic, message.getTaskId(), e);
            throw new BizException(503, "导入任务消息发送失败: " + e.getMessage(), e);
        }
    }
}
