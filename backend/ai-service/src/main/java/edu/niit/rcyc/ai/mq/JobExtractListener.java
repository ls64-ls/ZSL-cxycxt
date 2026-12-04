package edu.niit.rcyc.ai.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.service.ExtractionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "${rcyc.mq.extract-topic:job-extract-topic}",
        consumerGroup = "ai-extract-consumer",
        maxReconsumeTimes = 3)
public class JobExtractListener implements RocketMQListener<String> {

    private final ObjectMapper objectMapper;
    private final ExtractionService extractionService;

    @Override
    public void onMessage(String message) {
        try {
            ExtractMessage payload = objectMapper.readValue(message, ExtractMessage.class);
            if (payload == null || payload.getJobId() == null) {
                throw new IllegalArgumentException("抽取消息缺少 jobId: " + message);
            }
            extractionService.extractForJob(payload.getJobId());
        } catch (Exception e) {
            log.error("处理岗位抽取消息失败, message={}", message, e);
            throw new IllegalStateException("处理岗位抽取消息失败", e);
        }
    }
}
