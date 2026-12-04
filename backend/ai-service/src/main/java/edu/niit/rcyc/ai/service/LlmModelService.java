package edu.niit.rcyc.ai.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import edu.niit.rcyc.ai.common.BizException;
import edu.niit.rcyc.ai.dto.LlmModelRequest;
import edu.niit.rcyc.ai.dto.LlmModelView;
import edu.niit.rcyc.ai.entity.LlmModel;
import edu.niit.rcyc.ai.mapper.LlmModelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LlmModelService {

    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_DISABLED = 0;
    private static final int CURRENT_YES = 1;
    private static final int CURRENT_NO = 0;

    private final LlmModelMapper llmModelMapper;

    public List<LlmModelView> listModels() {
        List<LlmModel> models = llmModelMapper.selectList(new LambdaQueryWrapper<LlmModel>()
                .orderByDesc(LlmModel::getIsCurrent)
                .orderByDesc(LlmModel::getStatus)
                .orderByAsc(LlmModel::getId));
        Map<String, Long> callCounts = yearCallCounts();
        List<LlmModelView> views = new ArrayList<LlmModelView>();
        for (LlmModel model : models) {
            long calls = callCounts.getOrDefault(model.getModelCode(), 0L);
            views.add(toView(model, calls));
        }
        return views;
    }

    public LlmModelView create(LlmModelRequest request) {
        LlmModel model = new LlmModel();
        model.setModelName(requireText(request.getModelName(), "模型名称不能为空"));
        model.setModelCode(requireText(request.getModelCode(), "模型标识不能为空"));
        model.setProvider(trimToDefault(request.getProvider(), "自定义"));
        model.setAccessType(trimToDefault(request.getAccessType(), "API"));
        model.setBaseUrl(requireText(request.getBaseUrl(), "API Base URL 不能为空"));
        model.setApiKey(trimToNull(request.getApiKey()));
        model.setStatus(request.getStatus() == null ? STATUS_ENABLED : normalizeStatus(request.getStatus()));
        model.setRemark(trimToNull(request.getRemark()));
        model.setIsCurrent(hasCurrentModel() ? CURRENT_NO : CURRENT_YES);
        llmModelMapper.insert(model);
        return toView(llmModelMapper.selectById(model.getId()), 0L);
    }

    public LlmModelView update(Long id, LlmModelRequest request) {
        LlmModel existing = requireModel(id);
        String apiKey = trimToNull(request.getApiKey());
        Integer status = request.getStatus() == null ? existing.getStatus() : normalizeStatus(request.getStatus());
        if (isCurrent(existing) && status == STATUS_DISABLED) {
            throw new BizException(400, "当前使用的模型不可停用，请先切换其他模型");
        }
        String modelName = requireText(request.getModelName(), "模型名称不能为空");
        String modelCode = requireText(request.getModelCode(), "模型标识不能为空");
        String provider = trimToDefault(request.getProvider(), "自定义");
        String accessType = trimToDefault(request.getAccessType(), "API");
        String baseUrl = requireText(request.getBaseUrl(), "API Base URL 不能为空");
        String remark = trimToNull(request.getRemark());
        // 不写 updated_at，交给数据库 ON UPDATE CURRENT_TIMESTAMP，避免 JVM 与 MySQL 时区不一致
        llmModelMapper.update(null, new LambdaUpdateWrapper<LlmModel>()
                .eq(LlmModel::getId, id)
                .set(LlmModel::getModelName, modelName)
                .set(LlmModel::getModelCode, modelCode)
                .set(LlmModel::getProvider, provider)
                .set(LlmModel::getAccessType, accessType)
                .set(LlmModel::getBaseUrl, baseUrl)
                .set(apiKey != null, LlmModel::getApiKey, apiKey)
                .set(LlmModel::getStatus, status)
                .set(LlmModel::getRemark, remark));
        LlmModel saved = requireModel(id);
        return toView(saved, yearCallCounts().getOrDefault(saved.getModelCode(), 0L));
    }

    public void delete(Long id) {
        LlmModel existing = requireModel(id);
        if (isCurrent(existing)) {
            throw new BizException(400, "当前使用的模型不可删除，请先切换其他模型");
        }
        llmModelMapper.deleteById(id);
    }

    @Transactional
    public LlmModelView activate(Long id) {
        LlmModel model = requireModel(id);
        if (model.getStatus() == null || model.getStatus() != STATUS_ENABLED) {
            throw new BizException(400, "停用状态的模型不可设为当前");
        }
        llmModelMapper.update(null, new LambdaUpdateWrapper<LlmModel>()
                .eq(LlmModel::getIsCurrent, CURRENT_YES)
                .set(LlmModel::getIsCurrent, CURRENT_NO));
        llmModelMapper.update(null, new LambdaUpdateWrapper<LlmModel>()
                .eq(LlmModel::getId, id)
                .set(LlmModel::getIsCurrent, CURRENT_YES));
        LlmModel saved = requireModel(id);
        return toView(saved, yearCallCounts().getOrDefault(saved.getModelCode(), 0L));
    }

    private LlmModel requireModel(Long id) {
        LlmModel model = id == null ? null : llmModelMapper.selectById(id);
        if (model == null) {
            throw new BizException(404, "模型配置不存在");
        }
        return model;
    }

    private boolean hasCurrentModel() {
        Long count = llmModelMapper.selectCount(new LambdaQueryWrapper<LlmModel>()
                .eq(LlmModel::getIsCurrent, CURRENT_YES));
        return count != null && count > 0;
    }

    private Map<String, Long> yearCallCounts() {
        LocalDateTime yearStart = LocalDate.now().withMonth(1).withDayOfMonth(1).atStartOfDay();
        Map<String, Long> counts = new HashMap<String, Long>();
        for (Map<String, Object> row : llmModelMapper.countByModelSince(yearStart)) {
            Object modelName = row.get("modelName");
            Object total = row.get("total");
            if (modelName == null || !(total instanceof Number)) {
                continue;
            }
            counts.put(String.valueOf(modelName), ((Number) total).longValue());
        }
        return counts;
    }

    private LlmModelView toView(LlmModel model, long callCount) {
        String apiKey = model.getApiKey();
        return new LlmModelView(model.getId(), model.getModelName(), model.getModelCode(), model.getProvider(),
                model.getAccessType(), model.getBaseUrl(), model.getStatus(), model.getIsCurrent(),
                model.getRemark(), apiKey != null && !apiKey.trim().isEmpty(), callCount,
                model.getCreatedAt(), model.getUpdatedAt());
    }

    private boolean isCurrent(LlmModel model) {
        return model.getIsCurrent() != null && model.getIsCurrent() == CURRENT_YES;
    }

    private int normalizeStatus(Integer status) {
        return status != null && status == STATUS_ENABLED ? STATUS_ENABLED : STATUS_DISABLED;
    }

    private String requireText(String value, String message) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new BizException(400, message);
        }
        return trimmed;
    }

    private String trimToDefault(String value, String defaultValue) {
        String trimmed = trimToNull(value);
        return trimmed == null ? defaultValue : trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
