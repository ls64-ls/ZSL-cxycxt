package edu.niit.rcyc.ai.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.ai.client.DataServiceClient;
import edu.niit.rcyc.ai.client.dto.JobDetailDto;
import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.common.PageResponse;
import edu.niit.rcyc.ai.dto.ExtractionResponse;
import edu.niit.rcyc.ai.dto.ExtractionView;
import edu.niit.rcyc.ai.entity.ExtractionResult;
import edu.niit.rcyc.ai.llm.ExtractionPayload;
import edu.niit.rcyc.ai.llm.LlmClient;
import edu.niit.rcyc.ai.mapper.ExtractionResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExtractionService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final LlmClient llmClient;
    private final ExtractionResultMapper extractionResultMapper;
    private final ObjectMapper objectMapper;
    private final DataServiceClient dataServiceClient;
    private final AuditService auditService;

    @Value("${rcyc.internal.token}")
    private String internalToken;

    public ExtractionResponse extractForApi(String jobDescription, Long jobId, Long userId, String username) {
        ExtractionPayload payload = invokeLlm(jobDescription);
        if (jobId != null) {
            saveResult(jobId, payload);
        }
        auditService.record(userId, username, "AI_EXTRACT",
                jobId == null ? "job:text" : "job:" + jobId, "SUCCESS", buildDetail(payload));
        return new ExtractionResponse(payload.getSkills(), payload.getTools(), payload.getAbilities(),
                llmClient.modelName());
    }

    public void extractForJob(Long jobId) {
        if (jobId == null) {
            throw new IllegalArgumentException("jobId 不能为空");
        }
        String jobDescription = fetchJobDescription(jobId);
        ExtractionPayload payload = invokeLlm(jobDescription);
        saveResult(jobId, payload);
        notifyExtracted(jobId);
        auditService.record(1L, "ai", "AI_EXTRACT", "job:" + jobId, "SUCCESS", buildDetail(payload));
    }

    public PageResponse<ExtractionView> page(Integer page, Integer size, String keyword) {
        long current = page == null || page < 1 ? 1L : page.longValue();
        long pageSize = size == null || size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size.longValue(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<ExtractionResult> wrapper = new LambdaQueryWrapper<ExtractionResult>();
        String keywordValue = keyword == null ? null : keyword.trim();
        if (keywordValue != null && !keywordValue.isEmpty()) {
            final String cond = keywordValue;
            wrapper.and(w -> w.like(ExtractionResult::getSkills, cond)
                    .or().like(ExtractionResult::getTools, cond)
                    .or().like(ExtractionResult::getAbilities, cond)
                    .or().like(ExtractionResult::getRawResponse, cond));
            Long numeric = parseLong(keywordValue);
            if (numeric != null) {
                wrapper.or().eq(ExtractionResult::getJobId, numeric);
            }
        }
        wrapper.orderByDesc(ExtractionResult::getId);

        Page<ExtractionResult> result = extractionResultMapper.selectPage(
                new Page<ExtractionResult>(current, pageSize), wrapper);
        List<ExtractionView> views = new ArrayList<ExtractionView>();
        for (ExtractionResult entity : result.getRecords()) {
            views.add(toView(entity));
        }
        return new PageResponse<ExtractionView>(views, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public ExtractionView getByJobId(Long jobId) {
        ExtractionResult entity = extractionResultMapper.selectOne(
                new LambdaQueryWrapper<ExtractionResult>().eq(ExtractionResult::getJobId, jobId));
        if (entity == null) {
            throw new BizException(404, "抽取结果不存在");
        }
        return toView(entity);
    }

    private ExtractionPayload invokeLlm(String jobDescription) {
        if (jobDescription == null || jobDescription.trim().isEmpty()) {
            throw new BizException(400, "岗位描述不能为空");
        }
        return llmClient.extract(jobDescription);
    }

    private void saveResult(Long jobId, ExtractionPayload payload) {
        ExtractionResult existing = extractionResultMapper.selectOne(
                new LambdaQueryWrapper<ExtractionResult>().eq(ExtractionResult::getJobId, jobId));
        if (existing == null) {
            ExtractionResult entity = new ExtractionResult();
            entity.setJobId(jobId);
            applyPayload(entity, payload);
            extractionResultMapper.insert(entity);
        } else {
            applyPayload(existing, payload);
            existing.setUpdatedAt(LocalDateTime.now());
            extractionResultMapper.updateById(existing);
        }
    }

    private void applyPayload(ExtractionResult entity, ExtractionPayload payload) {
        entity.setSkills(toJson(payload.getSkills()));
        entity.setTools(toJson(payload.getTools()));
        entity.setAbilities(toJson(payload.getAbilities()));
        entity.setRawResponse(payload.getRawResponse());
        entity.setModelName(llmClient.modelName());
        entity.setStatus("SUCCESS");
    }

    private ExtractionView toView(ExtractionResult entity) {
        return new ExtractionView(entity.getId(), entity.getJobId(), parseList(entity.getSkills()),
                parseList(entity.getTools()), parseList(entity.getAbilities()), entity.getModelName(),
                entity.getCreatedAt());
    }

    private String fetchJobDescription(Long jobId) {
        ApiResponse<JobDetailDto> response = dataServiceClient.getJob(jobId, internalToken);
        if (response == null || response.getCode() != 200 || response.getData() == null) {
            throw new IllegalStateException("获取岗位信息失败, jobId=" + jobId);
        }
        JobDetailDto job = response.getData();
        String text = firstNonBlank(job.getDescription(), job.getSkillsRequired(), job.getJobTitle());
        if (text == null) {
            throw new IllegalStateException("岗位描述为空, jobId=" + jobId);
        }
        return text;
    }

    private void notifyExtracted(Long jobId) {
        ApiResponse<Void> response = dataServiceClient.markExtracted(jobId, internalToken);
        if (response == null || response.getCode() != 200) {
            throw new IllegalStateException("通知 data-service 标记抽取完成失败, jobId=" + jobId);
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private String toJson(List<String> values) {
        List<String> safeValues = values == null ? Collections.<String>emptyList() : values;
        try {
            return objectMapper.writeValueAsString(safeValues);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("序列化抽取结果失败", e);
        }
    }

    private List<String> parseList(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<String>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("解析抽取结果失败", e);
        }
    }

    private Long parseLong(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String buildDetail(ExtractionPayload payload) {
        return "model=" + llmClient.modelName()
                + ";skills=" + payload.getSkills().size()
                + ";tools=" + payload.getTools().size()
                + ";abilities=" + payload.getAbilities().size();
    }
}
