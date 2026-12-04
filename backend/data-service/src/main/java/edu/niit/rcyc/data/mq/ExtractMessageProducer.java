package edu.niit.rcyc.data.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.config.RcycProperties;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class ExtractMessageProducer {

    private static final Logger log = LoggerFactory.getLogger(ExtractMessageProducer.class);

    private final RocketMQTemplate rocketMQTemplate;

    private final RcycProperties properties;

    private final ObjectMapper objectMapper;

    public ExtractMessageProducer(RocketMQTemplate rocketMQTemplate,
                                  RcycProperties properties,
                                  ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * 仅当 rcyc.mq.enabled=true 时发送；发送失败只记录日志，不影响入库。
     */
    public void sendExtract(final Long jobId) {
        if (!properties.getMq().isEnabled()) {
            return;
        }
        final String topic = properties.getMq().getExtractTopic();
        final String payload;
        try {
            payload = objectMapper.writeValueAsString(Collections.singletonMap("jobId", jobId));
        } catch (Exception e) {
            log.error("岗位抽取消息序列化失败: jobId={}", jobId, e);
            return;
        }
        try {
            rocketMQTemplate.asyncSend(topic, payload, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.debug("岗位抽取消息发送成功: jobId={}, msgId={}", jobId, sendResult.getMsgId());
                }

                @Override
                public void onException(Throwable throwable) {
                    log.error("岗位抽取消息发送失败: topic={}, jobId={}, reason={}", topic, jobId,
                            throwable.getMessage());
                }
            });
        } catch (Exception e) {
            log.error("岗位抽取消息发送异常: topic={}, jobId={}", topic, jobId, e);
        }
    }
}
