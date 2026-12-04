package edu.niit.rcyc.data.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.entity.CollectionTask;
import edu.niit.rcyc.data.mapper.CollectionTaskMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 采集任务执行器：FILE/IMPORT 读取本地模板，HTTP/API 下载合法公开文件后转交导入链路（增量由唯一键覆盖更新）。
 */
@Component
@RequiredArgsConstructor
public class CollectionTaskRunner {

    private static final Logger log = LoggerFactory.getLogger(CollectionTaskRunner.class);

    private static final int MAX_MESSAGE_LENGTH = 500;

    private final CollectionTaskMapper collectionTaskMapper;

    private final ImportService importService;

    private final Set<Long> running = ConcurrentHashMap.newKeySet();

    @Value("${rcyc.import.dir:./data/import}")
    private String importDir;

    public boolean isRunning(Long id) {
        return running.contains(id);
    }

    public void run(CollectionTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        if (!running.add(task.getId())) {
            log.warn("采集任务正在执行，跳过本次触发: id={}", task.getId());
            return;
        }
        try {
            Path file = resolveSource(task);
            String taskId = importService.submitPath(file,
                    task.getTaskName() + "-" + file.getFileName(), "COLLECT");
            updateResult(task.getId(), "SUCCESS", "已提交导入任务 " + taskId);
            log.info("采集任务已提交: id={}, name={}, importTaskId={}", task.getId(), task.getTaskName(), taskId);
        } catch (Exception e) {
            updateResult(task.getId(), "FAILED", e.getMessage());
            log.error("采集任务执行失败: id={}, name={}", task.getId(), task.getTaskName(), e);
        } finally {
            running.remove(task.getId());
        }
    }

    private Path resolveSource(CollectionTask task) throws IOException {
        String sourceType = task.getSourceType() == null
                ? "FILE" : task.getSourceType().trim().toUpperCase(Locale.ROOT);
        String source = task.getSourceUrl();
        if (source == null || source.trim().isEmpty()) {
            throw new BizException(422, "采集来源地址(sourceUrl)为空");
        }
        source = source.trim();
        if ("FILE".equals(sourceType) || "IMPORT".equals(sourceType)) {
            return resolveLocal(source);
        }
        if ("HTTP".equals(sourceType) || "API".equals(sourceType) || "CRAWLER".equals(sourceType)) {
            return download(task, source);
        }
        throw new BizException(422, "不支持的采集来源类型: " + sourceType);
    }

    private Path resolveLocal(String source) {
        Path path = Paths.get(source);
        if (!path.isAbsolute()) {
            path = Paths.get(importDir).toAbsolutePath().normalize().resolve(source).normalize();
        }
        if (!Files.isRegularFile(path)) {
            throw new BizException(404, "采集文件不存在: " + path);
        }
        return path;
    }

    private Path download(CollectionTask task, String source) throws IOException {
        String extension = extensionOf(source);
        Path directory = Paths.get(importDir).toAbsolutePath().normalize().resolve("collect");
        Files.createDirectories(directory);
        Path target = directory.resolve("collect-" + task.getId() + "-" + System.currentTimeMillis()
                + "." + extension);
        HttpURLConnection connection = (HttpURLConnection) new URL(source).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(60000);
        connection.setRequestProperty("User-Agent", "rcyc-collector/1.0");
        try {
            int code = connection.getResponseCode();
            if (code / 100 != 2) {
                throw new BizException(502, "采集下载失败: HTTP " + code);
            }
            try (InputStream input = connection.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            connection.disconnect();
        }
        return target;
    }

    private String extensionOf(String url) {
        String path = url;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        int slash = path.lastIndexOf('/');
        String name = slash >= 0 ? path.substring(slash + 1) : path;
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return "csv";
        }
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return "xlsx".equals(extension) || "xls".equals(extension) || "csv".equals(extension)
                ? extension : "csv";
    }

    private void updateResult(Long id, String status, String message) {
        collectionTaskMapper.update(null, Wrappers.<CollectionTask>lambdaUpdate()
                .eq(CollectionTask::getId, id)
                .set(CollectionTask::getLastRunAt, LocalDateTime.now())
                .set(CollectionTask::getLastStatus, status)
                .set(CollectionTask::getLastMessage, truncate(message)));
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > MAX_MESSAGE_LENGTH ? message.substring(0, MAX_MESSAGE_LENGTH) : message;
    }
}
