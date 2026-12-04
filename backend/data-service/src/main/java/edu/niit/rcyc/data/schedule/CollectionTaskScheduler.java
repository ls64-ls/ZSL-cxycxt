package edu.niit.rcyc.data.schedule;

import java.time.LocalDateTime;
import java.util.List;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.niit.rcyc.data.entity.CollectionTask;
import edu.niit.rcyc.data.mapper.CollectionTaskMapper;
import edu.niit.rcyc.data.service.CollectionTaskRunner;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

/**
 * 采集任务调度：按 Spring 6 段 Cron（秒 分 时 日 月 周）扫描到期任务并触发执行。
 */
@Component
@RequiredArgsConstructor
public class CollectionTaskScheduler {

    private static final Logger log = LoggerFactory.getLogger(CollectionTaskScheduler.class);

    private final CollectionTaskMapper collectionTaskMapper;

    private final CollectionTaskRunner collectionTaskRunner;

    @Scheduled(initialDelayString = "${rcyc.collect.initial-delay-ms:30000}",
            fixedDelayString = "${rcyc.collect.scan-ms:60000}")
    public void scan() {
        List<CollectionTask> tasks = collectionTaskMapper.selectList(
                Wrappers.<CollectionTask>lambdaQuery().eq(CollectionTask::getStatus, 1));
        if (tasks.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (CollectionTask task : tasks) {
            String cron = task.getCronExpr();
            if (cron == null || cron.trim().isEmpty()) {
                continue;
            }
            try {
                CronExpression expression = CronExpression.parse(cron.trim());
                LocalDateTime reference = task.getLastRunAt() != null
                        ? task.getLastRunAt() : task.getCreatedAt();
                if (reference == null) {
                    reference = LocalDateTime.now().minusMinutes(1);
                }
                LocalDateTime next = expression.next(reference);
                if (next == null || next.isAfter(now)) {
                    continue;
                }
                if (collectionTaskRunner.isRunning(task.getId())) {
                    continue;
                }
                log.info("触发采集任务: id={}, name={}, cron={}", task.getId(), task.getTaskName(), cron);
                collectionTaskRunner.run(task);
            } catch (IllegalArgumentException e) {
                log.error("采集任务 Cron 表达式非法，已停用: id={}, cron={}", task.getId(), cron);
                collectionTaskMapper.update(null, Wrappers.<CollectionTask>lambdaUpdate()
                        .eq(CollectionTask::getId, task.getId())
                        .set(CollectionTask::getStatus, 0)
                        .set(CollectionTask::getLastStatus, "FAILED")
                        .set(CollectionTask::getLastMessage, "Cron 表达式非法，已自动停用: " + cron));
            }
        }
    }
}
