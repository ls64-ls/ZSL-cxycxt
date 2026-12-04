package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.entity.ReportTask;
import edu.niit.rcyc.data.mapper.ReportTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 报告异步生成：提交后立即返回任务号，后台线程渲染 Word/PDF/Excel 并落盘，前端轮询进度后下载。
 */
@Service
public class ReportTaskService {

    private static final Logger log = LoggerFactory.getLogger(ReportTaskService.class);

    private static final DateTimeFormatter TASK_ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final String TYPE_DOCX = "ANNUAL_DOCX";

    private static final String TYPE_PDF = "ANNUAL_PDF";

    private static final String TYPE_EXCEL = "ANNUAL_EXCEL";

    private final ReportTaskMapper reportTaskMapper;

    private final ReportService reportService;

    private final ThreadPoolTaskExecutor reportExecutor;

    @Value("${rcyc.report.dir:./data/report}")
    private String reportDir;

    public ReportTaskService(ReportTaskMapper reportTaskMapper, ReportService reportService,
                             @Qualifier("importExecutor") ThreadPoolTaskExecutor reportExecutor) {
        this.reportTaskMapper = reportTaskMapper;
        this.reportService = reportService;
        this.reportExecutor = reportExecutor;
    }

    public ReportTask submit(String format, Integer year, String username) {
        final String reportType = resolveType(format);
        final int targetYear = year == null ? LocalDate.now().getYear() : year;
        ReportTask task = new ReportTask();
        task.setTaskId(generateTaskId());
        task.setReportType(reportType);
        task.setReportYear(targetYear);
        task.setStatus("PENDING");
        task.setFileSize(0L);
        task.setCreatedBy(username);
        reportTaskMapper.insert(task);
        reportExecutor.execute(() -> generate(task.getTaskId(), reportType, targetYear));
        return task;
    }

    public Page<ReportTask> page(long page, long size) {
        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? 10 : Math.min(size, 50);
        return reportTaskMapper.selectPage(new Page<ReportTask>(safePage, safeSize),
                Wrappers.<ReportTask>lambdaQuery()
                        .orderByDesc(ReportTask::getCreatedAt)
                        .orderByDesc(ReportTask::getId));
    }

    public ReportTask get(String taskId) {
        ReportTask task = reportTaskMapper.selectOne(
                Wrappers.<ReportTask>lambdaQuery().eq(ReportTask::getTaskId, taskId));
        if (task == null) {
            throw new BizException(404, "报告任务不存在: " + taskId);
        }
        return task;
    }

    public byte[] readFile(ReportTask task) {
        if (!"DONE".equals(task.getStatus())) {
            throw new BizException(409, "报告尚未生成完成: " + task.getStatus());
        }
        Path file = Paths.get(reportDir).toAbsolutePath().normalize().resolve(task.getFileName());
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            log.error("读取报告文件失败: taskId={}, file={}", task.getTaskId(), file, e);
            throw new BizException(500, "读取报告文件失败: " + e.getMessage(), e);
        }
    }

    private void generate(String taskId, String reportType, int year) {
        updateStatus(taskId, "RUNNING", null);
        try {
            byte[] content;
            String extension;
            if (TYPE_PDF.equals(reportType)) {
                content = reportService.buildPdf(year);
                extension = ".pdf";
            } else if (TYPE_EXCEL.equals(reportType)) {
                content = reportService.buildExcel(year);
                extension = ".xlsx";
            } else {
                content = reportService.buildDocx(year);
                extension = ".docx";
            }
            String fileName = taskId + extension;
            Path directory = Paths.get(reportDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Files.write(directory.resolve(fileName), content);
            reportTaskMapper.update(null, Wrappers.<ReportTask>lambdaUpdate()
                    .eq(ReportTask::getTaskId, taskId)
                    .set(ReportTask::getStatus, "DONE")
                    .set(ReportTask::getFileName, fileName)
                    .set(ReportTask::getFileSize, (long) content.length)
                    .set(ReportTask::getFinishedAt, LocalDateTime.now()));
            log.info("报告生成完成: taskId={}, type={}, year={}, size={}", taskId, reportType, year, content.length);
        } catch (Exception e) {
            log.error("报告生成失败: taskId={}, type={}, year={}", taskId, reportType, year, e);
            updateStatus(taskId, "FAILED", truncate(e.getMessage()));
        }
    }

    private void updateStatus(String taskId, String status, String message) {
        reportTaskMapper.update(null, Wrappers.<ReportTask>lambdaUpdate()
                .eq(ReportTask::getTaskId, taskId)
                .set(ReportTask::getStatus, status)
                .set(ReportTask::getMessage, message)
                .set("FAILED".equals(status), ReportTask::getFinishedAt, LocalDateTime.now()));
    }

    private String resolveType(String format) {
        String value = format == null ? "docx" : format.trim().toLowerCase(Locale.ROOT);
        if ("docx".equals(value)) {
            return TYPE_DOCX;
        }
        if ("pdf".equals(value)) {
            return TYPE_PDF;
        }
        if ("excel".equals(value) || "xlsx".equals(value)) {
            return TYPE_EXCEL;
        }
        throw new BizException(422, "format 仅支持 docx、pdf 或 excel");
    }

    private String generateTaskId() {
        final String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder suffix = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            suffix.append(alphabet.charAt(ThreadLocalRandom.current().nextInt(alphabet.length())));
        }
        return "RPT-" + LocalDateTime.now().format(TASK_ID_FORMAT) + "-" + suffix;
    }

    private String truncate(String message) {
        if (message == null) {
            return "报告生成失败";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
