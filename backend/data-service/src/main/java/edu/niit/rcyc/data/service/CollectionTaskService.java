package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.entity.CollectionTask;
import edu.niit.rcyc.data.mapper.CollectionTaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CollectionTaskService {

    private final CollectionTaskMapper collectionTaskMapper;

    private final CollectionTaskRunner collectionTaskRunner;

    public Page<CollectionTask> page(long page, long size) {
        return collectionTaskMapper.selectPage(new Page<CollectionTask>(page, size),
                Wrappers.<CollectionTask>lambdaQuery().orderByDesc(CollectionTask::getId));
    }

    public CollectionTask create(CollectionTask task) {
        if (task == null || !hasText(task.getTaskName())) {
            throw new BizException(400, "任务名称不能为空");
        }
        task.setId(null);
        validate(task);
        if (!hasText(task.getSourceType())) {
            task.setSourceType("FILE");
        }
        if (task.getStatus() == null) {
            task.setStatus(1);
        }
        collectionTaskMapper.insert(task);
        return collectionTaskMapper.selectById(task.getId());
    }

    public CollectionTask update(Long id, CollectionTask task) {
        requireExists(id);
        if (task == null || !hasText(task.getTaskName())) {
            throw new BizException(400, "任务名称不能为空");
        }
        validate(task);
        CollectionTask update = new CollectionTask();
        update.setId(id);
        update.setTaskName(task.getTaskName());
        update.setSourceType(task.getSourceType());
        update.setSourceUrl(task.getSourceUrl());
        update.setCronExpr(task.getCronExpr());
        update.setStatus(task.getStatus());
        collectionTaskMapper.updateById(update);
        return collectionTaskMapper.selectById(id);
    }

    /**
     * 手工补录/立即执行：不改变定时计划，仅触发一次采集。
     */
    public CollectionTask runNow(Long id) {
        CollectionTask task = requireTask(id);
        collectionTaskRunner.run(task);
        return collectionTaskMapper.selectById(id);
    }

    public void delete(Long id) {
        requireExists(id);
        collectionTaskMapper.deleteById(id);
    }

    private CollectionTask requireTask(Long id) {
        CollectionTask task = id == null ? null : collectionTaskMapper.selectById(id);
        if (task == null) {
            throw new BizException(404, "采集任务不存在: " + id);
        }
        return task;
    }

    private void requireExists(Long id) {
        requireTask(id);
    }

    private void validate(CollectionTask task) {
        if (!hasText(task.getSourceUrl())) {
            throw new BizException(400, "采集来源地址(sourceUrl)不能为空");
        }
        String cron = task.getCronExpr();
        if (hasText(cron) && !CronExpression.isValidExpression(cron.trim())) {
            throw new BizException(422, "Cron 表达式非法，需为 6 段格式（秒 分 时 日 月 周）: " + cron);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
