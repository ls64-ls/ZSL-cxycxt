package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.client.UserAuditClient;
import edu.niit.rcyc.data.config.RcycProperties;
import edu.niit.rcyc.data.dto.AuditRequest;
import edu.niit.rcyc.data.dto.ImportError;
import edu.niit.rcyc.data.dto.ImportMessage;
import edu.niit.rcyc.data.dto.JobImportRow;
import edu.niit.rcyc.data.dto.JobSampleDocument;
import edu.niit.rcyc.data.entity.Company;
import edu.niit.rcyc.data.entity.DataQualityIssue;
import edu.niit.rcyc.data.entity.DataSourceTrace;
import edu.niit.rcyc.data.entity.ImportTask;
import edu.niit.rcyc.data.entity.JobSample;
import edu.niit.rcyc.data.entity.JobSkill;
import edu.niit.rcyc.data.entity.SkillTag;
import edu.niit.rcyc.data.mapper.CompanyMapper;
import edu.niit.rcyc.data.mapper.DataQualityIssueMapper;
import edu.niit.rcyc.data.mapper.DataSourceTraceMapper;
import edu.niit.rcyc.data.mapper.ImportTaskMapper;
import edu.niit.rcyc.data.mapper.JobSampleMapper;
import edu.niit.rcyc.data.mapper.JobSkillMapper;
import edu.niit.rcyc.data.mapper.SkillTagMapper;
import edu.niit.rcyc.data.mq.ExtractMessageProducer;
import edu.niit.rcyc.data.support.QualityIssueType;
import edu.niit.rcyc.data.support.QualityScorer;
import edu.niit.rcyc.data.support.RegionResolver;
import edu.niit.rcyc.data.support.SalaryParser;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 导入处理器：解析 → 去重写入 → 溯源/技能/质量问题 → ES 同步 → 抽取消息 → 任务统计（AC-DATA-01/02/03）。
 */
@Service
@RequiredArgsConstructor
public class ImportProcessor {

    private static final Logger log = LoggerFactory.getLogger(ImportProcessor.class);

    private static final int CHUNK_SIZE = 5000;

    private static final int MAX_ERRORS = 200;

    private static final int MAX_DETAIL_LENGTH = 500;

    private static final DateTimeFormatter KEY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final DateTimeFormatter[] DATE_TIME_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/M/d")
    };

    private final ImportTaskMapper importTaskMapper;

    private final JobSampleMapper jobSampleMapper;

    private final CompanyMapper companyMapper;

    private final DataSourceTraceMapper traceMapper;

    private final SkillTagMapper skillTagMapper;

    private final JobSkillMapper jobSkillMapper;

    private final DataQualityIssueMapper issueMapper;

    private final ImportFileReader fileReader;

    private final JobSearchService searchService;

    private final ExtractMessageProducer extractMessageProducer;

    private final UserAuditClient userAuditClient;

    private final RcycProperties properties;

    private final ObjectMapper objectMapper;

    private final TransactionTemplate transactionTemplate;

    private final ThreadPoolTaskExecutor importExecutor;

    @CacheEvict(cacheNames = {"dashboard", "skillHeat", "monthlyStats", "jobDetail"}, allEntries = true)
    public void process(ImportMessage message) {
        final String taskId = message.getTaskId();
        ImportTask task = importTaskMapper.selectOne(
                Wrappers.<ImportTask>lambdaQuery().eq(ImportTask::getTaskId, taskId));
        if (task == null) {
            log.error("导入任务不存在: taskId={}", taskId);
            throw new IllegalStateException("导入任务不存在: " + taskId);
        }
        importTaskMapper.update(null, Wrappers.<ImportTask>lambdaUpdate()
                .eq(ImportTask::getTaskId, taskId)
                .set(ImportTask::getStatus, "RUNNING"));
        log.info("开始处理导入任务: taskId={}, file={}", taskId, message.getFilePath());

        int total = 0;
        int success = 0;
        int failed = 0;
        List<ImportError> errors = new ArrayList<ImportError>();
        try {
            LocalDateTime fallbackCollectedAt = LocalDate.now().atStartOfDay();
            List<ParsedRow> rows = parseRows(message, fallbackCollectedAt, errors);
            total = rows.size() + errors.size();
            log.info("任务 {} 解析完成: total={}, valid={}, invalid={}", taskId, total, rows.size(), errors.size());
            PersistResult persisted;
            if (!rows.isEmpty()) {
                persisted = persist(taskId, rows);
            } else {
                persisted = new PersistResult(new HashMap<String, Long>());
            }
            success = rows.size();
            failed = errors.size();
            updateTask(taskId, "DONE", total, success, failed, errors, LocalDateTime.now());
            log.info("导入任务 {} 处理完成: total={}, success={}, failed={}", taskId, total, success, failed);
            schedulePostProcessing(message, rows, errors, persisted, success, failed);
        } catch (Exception e) {
            log.error("导入任务 {} 处理失败", taskId, e);
            failed = Math.max(failed, total - success);
            List<ImportError> failureErrors = new ArrayList<ImportError>(errors);
            failureErrors.add(new ImportError(0, "任务失败: " + e + "\n" + stackTrace(e)));
            updateTask(taskId, "FAILED", total, success, failed, failureErrors, LocalDateTime.now());
            audit(message, "FAILED", "导入失败: " + e.getMessage());
        }
    }

    /**
     * 同步写入企业主数据与岗位样本，保证导入结果返回时岗位数据已可查询（AC-DATA-01）。
     */
    private PersistResult persist(String taskId, List<ParsedRow> rows) {
        return transactionTemplate.execute(status -> {
            fillCompanyIds(rows);
            Map<String, Long> idByKey = saveJobs(taskId, rows);
            return new PersistResult(idByKey);
        });
    }

    /**
     * 溯源、技能、质量问题、ES 索引与抽取消息投递不阻塞导入结果返回；失败仅记录日志，不影响已入库数据。
     */
    private void schedulePostProcessing(final ImportMessage message, final List<ParsedRow> rows,
                                        final List<ImportError> errors, final PersistResult persisted,
                                        final int success, final int failed) {
        importExecutor.execute(() -> {
            String result = "SUCCESS";
            try {
                Map<Long, List<String>> skillsByJob = transactionTemplate.execute(status -> {
                    Map<Long, List<String>> skills = rows.isEmpty()
                            ? new HashMap<Long, List<String>>()
                            : writeTracesAndSkills(message.getTaskId(), rows, persisted.idByKey, message.getChannel());
                    writeQualityIssues(message.getTaskId(), rows, errors, persisted.idByKey);
                    return skills;
                });
                syncElasticsearch(message.getTaskId(), rows, persisted.idByKey, skillsByJob);
                dispatchExtract(persisted.idByKey);
            } catch (Exception e) {
                result = "PARTIAL";
                log.error("导入后处理失败: taskId={}", message.getTaskId(), e);
            }
            audit(message, result, "成功 " + success + " 条，失败 " + failed + " 条");
        });
    }

    private List<ParsedRow> parseRows(ImportMessage message, LocalDateTime fallbackCollectedAt,
                                      List<ImportError> errors) {
        List<ImportFileReader.ImportRawRow> rawRows = fileReader.read(message.getFilePath());
        List<ParsedRow> rows = new ArrayList<ParsedRow>();
        for (ImportFileReader.ImportRawRow raw : rawRows) {
            JobImportRow source = raw.getRow();
            String companyName = trimToEmpty(source.getCompanyName());
            String jobTitle = trimToEmpty(source.getJobTitle());
            if (companyName.isEmpty() || jobTitle.isEmpty()) {
                String reason;
                if (companyName.isEmpty() && jobTitle.isEmpty()) {
                    reason = "企业名称与岗位名称为空";
                } else if (companyName.isEmpty()) {
                    reason = "企业名称为空";
                } else {
                    reason = "岗位名称为空";
                }
                log.warn("任务 {} 第 {} 行数据无效: {}", message.getTaskId(), raw.getRowNumber(), reason);
                errors.add(new ImportError(raw.getRowNumber(), reason));
                continue;
            }
            JobSample job = buildJob(source, message.getTaskId(),
                    resolveCollectedAt(source, fallbackCollectedAt), raw.getRowNumber());
            QualityScorer.Result quality = QualityScorer.evaluate(job);
            job.setQualityScore(BigDecimal.valueOf(quality.getScore()));
            rows.add(new ParsedRow(raw.getRowNumber(), source, job, quality.getIssues()));
        }
        return rows;
    }

    private JobSample buildJob(JobImportRow source, String taskId, LocalDateTime collectedAt, int rowNumber) {
        SalaryParser.SalaryRange salary = SalaryParser.parse(source.getSalary());
        String description = trimToEmpty(source.getDescription());
        String location = trimToEmpty(source.getWorkLocation());
        return JobSample.builder()
                .jobTitle(trimToEmpty(source.getJobTitle()))
                .companyName(trimToEmpty(source.getCompanyName()))
                .industry(trimToEmpty(source.getIndustry()))
                .companyScale(trimToEmpty(source.getCompanyScale()))
                .companyAddress(trimToEmpty(source.getCompanyAddress()))
                .region(RegionResolver.resolve(location))
                .city(location)
                .salaryMin(salary.getMin())
                .salaryMax(salary.getMax())
                .education(trimToEmpty(source.getEducation()))
                .experience(trimToEmpty(source.getExperience()))
                .jobStatus(trimToEmpty(source.getJobStatus()))
                .description(description)
                .skillsRequired(description)
                .sourceUrl("import://" + taskId + "#row" + rowNumber)
                .sourceChannel("IMPORT")
                .collectedAt(collectedAt)
                .importTaskId(taskId)
                .dataStatus(0)
                .deleted(0)
                .build();
    }

    /**
     * 解析行内可选发布时间列（发布时间/采集时间/日期），仅保留到天；缺失或非法时回退导入当天 00:00。
     */
    private LocalDateTime resolveCollectedAt(JobImportRow source, LocalDateTime fallback) {
        String text = firstNonBlank(source.getPublishTime(), source.getCollectedTime(), source.getDateText());
        if (text == null) {
            return fallback;
        }
        for (DateTimeFormatter formatter : DATE_TIME_FORMATS) {
            try {
                if (text.indexOf(':') >= 0) {
                    return LocalDateTime.parse(text, formatter).toLocalDate().atStartOfDay();
                }
                return LocalDate.parse(text, formatter).atStartOfDay();
            } catch (DateTimeParseException e) {
                log.trace("发布时间格式不匹配: value={}, pattern={}", text, formatter);
            }
        }
        log.warn("发布时间无法解析，回退导入当天 00:00: value={}", text);
        return fallback;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return null;
    }

    private void fillCompanyIds(List<ParsedRow> rows) {
        Map<String, Company> companies = new LinkedHashMap<String, Company>();
        for (ParsedRow row : rows) {
            JobSample job = row.getJob();
            String key = job.getCompanyName().toLowerCase(Locale.ROOT);
            if (!companies.containsKey(key)) {
                companies.put(key, Company.builder()
                        .companyName(job.getCompanyName())
                        .industry(job.getIndustry())
                        .scale(job.getCompanyScale())
                        .address(job.getCompanyAddress())
                        .intro(trimToEmpty(row.getSource().getCompanyIntro()))
                        .build());
            }
        }
        List<Company> companyList = new ArrayList<Company>(companies.values());
        for (int i = 0; i < companyList.size(); i += CHUNK_SIZE) {
            companyMapper.batchUpsert(companyList.subList(i, Math.min(i + CHUNK_SIZE, companyList.size())));
        }
        List<String> names = new ArrayList<String>(companyList.size());
        for (Company company : companyList) {
            names.add(company.getCompanyName());
        }
        Map<String, Long> idByName = new HashMap<String, Long>();
        for (int i = 0; i < names.size(); i += CHUNK_SIZE) {
            List<Company> saved = companyMapper.selectByNameIn(
                    names.subList(i, Math.min(i + CHUNK_SIZE, names.size())));
            for (Company company : saved) {
                idByName.put(company.getCompanyName().toLowerCase(Locale.ROOT), company.getId());
            }
        }
        for (ParsedRow row : rows) {
            row.getJob().setCompanyId(idByName.get(row.getJob().getCompanyName().toLowerCase(Locale.ROOT)));
        }
        log.info("企业信息写入完成: 涉及企业 {} 家", companyList.size());
    }

    private Map<String, Long> saveJobs(String taskId, List<ParsedRow> rows) {
        Set<String> seenKeys = new HashSet<String>();
        long selectMs = 0L;
        long upsertMs = 0L;
        for (int i = 0; i < rows.size(); i += CHUNK_SIZE) {
            List<ParsedRow> chunk = rows.subList(i, Math.min(i + CHUNK_SIZE, rows.size()));
            Set<String> companyNames = new LinkedHashSet<String>();
            Set<LocalDateTime> collectedTimes = new LinkedHashSet<LocalDateTime>();
            for (ParsedRow row : chunk) {
                companyNames.add(row.getJob().getCompanyName());
                collectedTimes.add(row.getJob().getCollectedAt());
            }
            Set<String> existingKeys = new HashSet<String>();
            long begin = System.currentTimeMillis();
            List<JobSample> identities = jobSampleMapper.selectIdentities(
                    new ArrayList<LocalDateTime>(collectedTimes), new ArrayList<String>(companyNames));
            selectMs += System.currentTimeMillis() - begin;
            for (JobSample identity : identities) {
                existingKeys.add(identityKey(identity.getCompanyName(), identity.getJobTitle(),
                        identity.getCollectedAt()));
            }
            List<JobSample> batch = new ArrayList<JobSample>(chunk.size());
            for (ParsedRow row : chunk) {
                String key = identityKey(row.getJob().getCompanyName(), row.getJob().getJobTitle(),
                        row.getJob().getCollectedAt());
                boolean firstSeen = seenKeys.add(key);
                if (existingKeys.contains(key) || !firstSeen) {
                    row.setDuplicate(true);
                }
                batch.add(row.getJob());
            }
            begin = System.currentTimeMillis();
            jobSampleMapper.batchUpsert(batch);
            upsertMs += System.currentTimeMillis() - begin;
        }
        long begin = System.currentTimeMillis();
        Map<String, Long> idByKey = new HashMap<String, Long>();
        for (JobSample saved : jobSampleMapper.selectByImportTaskId(taskId)) {
            String key = identityKey(saved.getCompanyName(), saved.getJobTitle(), saved.getCollectedAt());
            if (!idByKey.containsKey(key)) {
                idByKey.put(key, saved.getId());
            }
        }
        long lookupMs = System.currentTimeMillis() - begin;
        for (ParsedRow row : rows) {
            row.getJob().setId(idByKey.get(identityKey(row.getJob().getCompanyName(), row.getJob().getJobTitle(),
                    row.getJob().getCollectedAt())));
        }
        log.info("岗位数据写入完成: taskId={}, 唯一岗位 {} 条, 查重 {}ms, 写入 {}ms, 回查 {}ms", taskId,
                idByKey.size(), selectMs, upsertMs, lookupMs);
        return idByKey;
    }

    private Map<Long, List<String>> writeTracesAndSkills(String taskId, List<ParsedRow> rows,
                                                         Map<String, Long> idByKey, String channel) {
        List<SkillTag> dictionary = skillTagMapper.selectList(null);
        log.info("任务 {} 预加载技能字典 {} 条", taskId, dictionary.size());
        String traceChannel = channel == null || channel.trim().isEmpty() ? "IMPORT" : channel.trim();
        LocalDateTime now = LocalDateTime.now();
        List<DataSourceTrace> traces = new ArrayList<DataSourceTrace>();
        List<JobSkill> links = new ArrayList<JobSkill>();
        Set<Long> matchedTagIds = new HashSet<Long>();
        Set<Long> handledJobIds = new HashSet<Long>();
        Map<Long, List<String>> skillsByJob = new HashMap<Long, List<String>>();

        for (ParsedRow row : rows) {
            Long jobId = idByKey.get(identityKey(row.getJob().getCompanyName(), row.getJob().getJobTitle(),
                    row.getJob().getCollectedAt()));
            if (jobId == null) {
                log.error("任务 {} 第 {} 行未查询到入库记录: {}", taskId, row.getRowNumber(), row.getJob().getJobTitle());
                continue;
            }
            if (!handledJobIds.add(jobId)) {
                continue;
            }
            DataSourceTrace trace = new DataSourceTrace();
            trace.setJobId(jobId);
            trace.setOriginalUrl(row.getJob().getSourceUrl());
            trace.setChannel(traceChannel);
            trace.setTraceTime(now);
            traces.add(trace);

            List<String> skillNames = new ArrayList<String>();
            for (SkillTag tag : matchSkills(dictionary, row.getJob())) {
                skillNames.add(tag.getTagName());
                matchedTagIds.add(tag.getId());
                JobSkill link = new JobSkill();
                link.setJobId(jobId);
                link.setSkillTagId(tag.getId());
                links.add(link);
            }
            skillsByJob.put(jobId, skillNames);
        }

        for (int i = 0; i < traces.size(); i += CHUNK_SIZE) {
            traceMapper.insertBatch(traces.subList(i, Math.min(i + CHUNK_SIZE, traces.size())));
        }
        for (int i = 0; i < links.size(); i += CHUNK_SIZE) {
            jobSkillMapper.insertIgnoreBatch(links.subList(i, Math.min(i + CHUNK_SIZE, links.size())));
        }
        if (!matchedTagIds.isEmpty()) {
            skillTagMapper.markFirstSeen(new ArrayList<Long>(matchedTagIds), now);
        }
        log.info("任务 {} 溯源与技能写入完成: 溯源 {} 条, 技能关联 {} 条", taskId, traces.size(), links.size());
        return skillsByJob;
    }

    private List<SkillTag> matchSkills(List<SkillTag> dictionary, JobSample job) {
        String text = (job.getJobTitle() + " " + trimToEmpty(job.getDescription()) + " "
                + trimToEmpty(job.getSkillsRequired())).toLowerCase(Locale.ROOT);
        List<SkillTag> matched = new ArrayList<SkillTag>();
        for (SkillTag tag : dictionary) {
            if (tag.getTagName() == null || tag.getTagName().trim().isEmpty()) {
                continue;
            }
            if (text.contains(tag.getTagName().toLowerCase(Locale.ROOT))) {
                matched.add(tag);
            }
        }
        return matched;
    }

    private void writeQualityIssues(String taskId, List<ParsedRow> rows, List<ImportError> errors,
                                    Map<String, Long> idByKey) {
        List<DataQualityIssue> issues = new ArrayList<DataQualityIssue>();
        for (ParsedRow row : rows) {
            Long jobId = idByKey.get(identityKey(row.getJob().getCompanyName(), row.getJob().getJobTitle(),
                    row.getJob().getCollectedAt()));
            if (jobId == null) {
                continue;
            }
            for (QualityScorer.Issue issue : row.getIssues()) {
                issues.add(newIssue(jobId, taskId, issue.getType(), issue.getDetail()));
            }
            if (row.isDuplicate()) {
                issues.add(newIssue(jobId, taskId, QualityIssueType.DUPLICATE,
                        "企业+岗位+采集时间重复，已覆盖更新: " + row.getJob().getJobTitle()));
            }
        }
        for (ImportError error : errors) {
            issues.add(newIssue(null, taskId, QualityIssueType.MISSING,
                    "第" + error.getRow() + "行: " + error.getReason()));
        }
        insertIssues(issues);
        log.info("任务 {} 质量问题写入 {} 条", taskId, issues.size());
    }

    private void syncElasticsearch(String taskId, List<ParsedRow> rows, Map<String, Long> idByKey,
                                   Map<Long, List<String>> skillsByJob) {
        List<JobSampleDocument> documents = new ArrayList<JobSampleDocument>();
        Set<Long> added = new HashSet<Long>();
        for (ParsedRow row : rows) {
            Long jobId = idByKey.get(identityKey(row.getJob().getCompanyName(), row.getJob().getJobTitle(),
                    row.getJob().getCollectedAt()));
            if (jobId == null || !added.add(jobId)) {
                continue;
            }
            List<String> skills = skillsByJob.get(jobId);
            documents.add(searchService.buildDocument(row.getJob(),
                    skills == null ? Collections.<String>emptyList() : skills));
        }
        if (documents.isEmpty()) {
            return;
        }
        List<Long> failedJobIds = searchService.indexBatch(documents);
        if (!failedJobIds.isEmpty()) {
            List<DataQualityIssue> issues = new ArrayList<DataQualityIssue>(failedJobIds.size());
            for (Long jobId : failedJobIds) {
                issues.add(newIssue(jobId, taskId, QualityIssueType.INDEX_FAILED, "Elasticsearch 同步失败"));
            }
            insertIssues(issues);
        }
        log.info("任务 {} Elasticsearch 同步完成: 成功 {} 条, 失败 {} 条", taskId,
                documents.size() - failedJobIds.size(), failedJobIds.size());
    }

    private void dispatchExtract(Map<String, Long> idByKey) {
        if (!properties.getMq().isEnabled()) {
            log.info("rcyc.mq.enabled=false，跳过岗位抽取消息发送");
            return;
        }
        int sent = 0;
        for (Long jobId : idByKey.values()) {
            extractMessageProducer.sendExtract(jobId);
            sent++;
            if (sent % 200 == 0) {
                try {
                    Thread.sleep(100L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        log.info("岗位抽取消息发送完成: {} 条", sent);
    }

    private void insertIssues(List<DataQualityIssue> issues) {
        for (int i = 0; i < issues.size(); i += CHUNK_SIZE) {
            issueMapper.insertBatch(issues.subList(i, Math.min(i + CHUNK_SIZE, issues.size())));
        }
    }

    private DataQualityIssue newIssue(Long jobId, String taskId, String type, String detail) {
        DataQualityIssue issue = new DataQualityIssue();
        issue.setJobId(jobId);
        issue.setTaskId(taskId);
        issue.setIssueType(type);
        issue.setDetail(detail != null && detail.length() > MAX_DETAIL_LENGTH
                ? detail.substring(0, MAX_DETAIL_LENGTH) : detail);
        return issue;
    }

    private void updateTask(String taskId, String status, int total, int success, int failed,
                            List<ImportError> errors, LocalDateTime finishedAt) {
        importTaskMapper.update(null, Wrappers.<ImportTask>lambdaUpdate()
                .eq(ImportTask::getTaskId, taskId)
                .set(ImportTask::getStatus, status)
                .set(ImportTask::getTotal, total)
                .set(ImportTask::getSuccess, success)
                .set(ImportTask::getFailed, failed)
                .set(ImportTask::getErrorReport, toJson(errors))
                .set(ImportTask::getFinishedAt, finishedAt));
    }

    private void audit(ImportMessage message, String result, String detail) {
        AuditRequest request = new AuditRequest(message.getUserId(), message.getCreatedBy(),
                "DATA_IMPORT", message.getTaskId(), result, message.getIp(), detail);
        try {
            userAuditClient.audit(properties.getInternal().getToken(), request);
            log.info("导入审计已记录: taskId={}, result={}", message.getTaskId(), result);
        } catch (Exception e) {
            log.error("导入审计记录失败: taskId={}, result={}", message.getTaskId(), result, e);
        }
    }

    private String toJson(List<ImportError> errors) {
        List<ImportError> limited = errors.size() > MAX_ERRORS ? errors.subList(0, MAX_ERRORS) : errors;
        try {
            return objectMapper.writeValueAsString(limited);
        } catch (Exception e) {
            log.error("导入任务错误报告序列化失败", e);
            return "[]";
        }
    }

    /**
     * 唯一键：企业名 + 岗位名 + 发布时间（精确到天），与 uk_job_identity 一致（AC-DATA-03）。
     */
    private String identityKey(String companyName, String jobTitle, LocalDateTime collectedAt) {
        String company = companyName == null ? "" : companyName.trim().toLowerCase(Locale.ROOT);
        String title = jobTitle == null ? "" : jobTitle.trim().toLowerCase(Locale.ROOT);
        String time = collectedAt == null ? "" : collectedAt.format(KEY_TIME_FORMAT);
        return company + "\u0001" + title + "\u0001" + time;
    }

    private String stackTrace(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        String trace = writer.toString();
        return trace.length() > 8000 ? trace.substring(0, 8000) : trace;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    @Getter
    private static class PersistResult {

        private final Map<String, Long> idByKey;

        PersistResult(Map<String, Long> idByKey) {
            this.idByKey = idByKey;
        }
    }

    @Getter
    private static class ParsedRow {

        private final int rowNumber;

        private final JobImportRow source;

        private final JobSample job;

        private final List<QualityScorer.Issue> issues;

        private boolean duplicate;

        ParsedRow(int rowNumber, JobImportRow source, JobSample job, List<QualityScorer.Issue> issues) {
            this.rowNumber = rowNumber;
            this.source = source;
            this.job = job;
            this.issues = issues;
        }

        void setDuplicate(boolean duplicate) {
            this.duplicate = duplicate;
        }
    }
}
