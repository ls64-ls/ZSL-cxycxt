package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导入任务消息体（RocketMQ job-data-import-topic）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportMessage {

    private String taskId;

    private String filePath;

    private String fileName;

    private String createdBy;

    private Long userId;

    private String ip;

    private String channel;
}
