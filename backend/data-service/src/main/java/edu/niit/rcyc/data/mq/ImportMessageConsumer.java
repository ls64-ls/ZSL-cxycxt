package edu.niit.rcyc.data.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.dto.ImportMessage;
import edu.niit.rcyc.data.service.ImportProcessor;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RocketMQMessageListener(topic = "${rcyc.mq.import-topic:job-data-import-topic}",
        consumerGroup = "data-import-consumer",
        maxReconsumeTimes = 3)
public class ImportMessageConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(ImportMessageConsumer.class);

    private final ObjectMapper objectMapper;

    private final ImportProcessor importProcessor;

    public ImportMessageConsumer(ObjectMapper objectMapper, ImportProcessor importProcessor) {
        this.objectMapper = objectMapper;
        this.importProcessor = importProcessor;
    }

    @Override
    public void onMessage(String message) {
        log.info("收到导入任务消息: {}", message);
        ImportMessage importMessage;
        try {
            importMessage = objectMapper.readValue(message, ImportMessage.class);
        } catch (Exception e) {
            log.error("导入任务消息解析失败: {}", message, e);
            throw new IllegalArgumentException("导入任务消息格式非法: " + message, e);
        }
        importProcessor.process(importMessage);
    }
}
