package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.config.RcycProperties;
import edu.niit.rcyc.data.dto.ImportError;
import edu.niit.rcyc.data.dto.ImportMessage;
import edu.niit.rcyc.data.dto.ImportTaskDetail;
import edu.niit.rcyc.data.entity.ImportTask;
import edu.niit.rcyc.data.mapper.ImportTaskMapper;
import edu.niit.rcyc.data.mq.ImportMessageProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private static final DateTimeFormatter TASK_ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ImportTaskMapper importTaskMapper;

    private final ImportMessageProducer messageProducer;

    private final ImportProcessor importProcessor;

    private final RcycProperties properties;

    private final ObjectMapper objectMapper;

    @Value("${rcyc.import.dir:./data/import}")
    private String importDir;

    public ImportService(ImportTaskMapper importTaskMapper,
                         ImportMessageProducer messageProducer,
                         ImportProcessor importProcessor,
                         RcycProperties properties,
                         ObjectMapper objectMapper) {
        this.importTaskMapper = importTaskMapper;
        this.messageProducer = messageProducer;
        this.importProcessor = importProcessor;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String submit(MultipartFile file, String channel, Long userId, String username, String ip) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "上传文件为空");
        }
        String originalName = file.getOriginalFilename() == null
                ? "upload" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String extension = extensionOf(originalName);
        if (!"xlsx".equals(extension) && !"xls".equals(extension) && !"csv".equals(extension)) {
            throw new BizException(422, "仅支持 .xlsx/.xls/.csv 文件");
        }
        String taskId = generateTaskId();
        Path directory = Paths.get(importDir).toAbsolutePath().normalize();
        Path target = directory.resolve(taskId + "." + extension);
        try {
            Files.createDirectories(directory);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("保存导入文件失败: taskId={}, target={}", taskId, target, e);
            throw new BizException(500, "保存导入文件失败: " + e.getMessage(), e);
        }

        return registerTask(taskId, target, originalName, channel, userId, username, ip);
    }

    /**
     * 供定时采集任务使用：把本地文件登记为一次导入任务（复制到导入目录后异步处理）。
     * 增量语义由导入链路的唯一键覆盖更新保证（AC-DATA-03）。
     */
    public String submitPath(Path source, String displayName, String channel) {
        if (source == null || !Files.isRegularFile(source)) {
            throw new BizException(400, "采集文件不存在: " + source);
        }
        String originalName = displayName == null || displayName.trim().isEmpty()
                ? source.getFileName().toString() : displayName.trim();
        String extension = extensionOf(source.getFileName().toString());
        if (!isSupportedExtension(extension)) {
            throw new BizException(422, "采集文件仅支持 .xlsx/.xls/.csv: " + originalName);
        }
        String taskId = generateTaskId();
        Path directory = Paths.get(importDir).toAbsolutePath().normalize();
        Path target = directory.resolve(taskId + "." + extension);
        try {
            Files.createDirectories(directory);
            if (!source.toAbsolutePath().normalize().equals(target.toAbsolutePath().normalize())) {
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("复制采集文件失败: source={}, target={}", source, target, e);
            throw new BizException(500, "复制采集文件失败: " + e.getMessage(), e);
        }
        return registerTask(taskId, target, originalName, channel, null, "collector", null);
    }

    private String registerTask(String taskId, Path target, String originalName, String channel,
                                Long userId, String username, String ip) {
        ImportTask task = new ImportTask();
        task.setTaskId(taskId);
        task.setFileName(originalName);
        task.setStatus("PENDING");
        task.setTotal(0);
        task.setSuccess(0);
        task.setFailed(0);
        task.setCreatedBy(username);
        importTaskMapper.insert(task);
        log.info("导入任务已创建: taskId={}, file={}, createdBy={}, channel={}", taskId, target, username, channel);

        ImportMessage message = new ImportMessage(taskId, target.toString(), originalName, username, userId, ip, channel);
        if (properties.getMq().isEnabled()) {
            messageProducer.send(message);
        } else {
            log.info("rcyc.mq.enabled=false，同步处理导入任务 {}", taskId);
            importProcessor.process(message);
        }
        return taskId;
    }

    private boolean isSupportedExtension(String extension) {
        return "xlsx".equals(extension) || "xls".equals(extension) || "csv".equals(extension);
    }

    public ImportTaskDetail getTask(String taskId) {
        ImportTask task = importTaskMapper.selectOne(
                Wrappers.<ImportTask>lambdaQuery().eq(ImportTask::getTaskId, taskId));
        if (task == null) {
            throw new BizException(404, "导入任务不存在: " + taskId);
        }
        ImportTaskDetail detail = new ImportTaskDetail();
        detail.setTaskId(task.getTaskId());
        detail.setFileName(task.getFileName());
        detail.setStatus(task.getStatus());
        detail.setTotal(task.getTotal());
        detail.setSuccess(task.getSuccess());
        detail.setFailed(task.getFailed());
        detail.setCreatedAt(task.getCreatedAt());
        detail.setFinishedAt(task.getFinishedAt());
        detail.setErrors(parseErrors(task.getErrorReport()));
        return detail;
    }

    public Page<ImportTask> pageTasks(long page, long size) {
        return importTaskMapper.selectPage(new Page<ImportTask>(page, size),
                Wrappers.<ImportTask>lambdaQuery().orderByDesc(ImportTask::getId));
    }

    private List<ImportError> parseErrors(String errorReport) {
        if (errorReport == null || errorReport.trim().isEmpty()) {
            return new ArrayList<ImportError>();
        }
        try {
            return objectMapper.readValue(errorReport, new TypeReference<List<ImportError>>() {
            });
        } catch (Exception e) {
            log.error("导入任务错误报告解析失败: {}", errorReport, e);
            return new ArrayList<ImportError>();
        }
    }

    private String generateTaskId() {
        final String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder suffix = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            suffix.append(alphabet.charAt(ThreadLocalRandom.current().nextInt(alphabet.length())));
        }
        return "IMP-" + LocalDateTime.now().format(TASK_ID_FORMAT) + "-" + suffix;
    }

    private String extensionOf(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
