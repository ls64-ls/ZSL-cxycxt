package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.ImportTaskDetail;
import edu.niit.rcyc.data.dto.IssueTypeCount;
import edu.niit.rcyc.data.dto.QualityReport;
import edu.niit.rcyc.data.entity.DataQualityIssue;
import edu.niit.rcyc.data.mapper.DataQualityIssueMapper;
import edu.niit.rcyc.data.mapper.StatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QualityService {

    private final DataQualityIssueMapper issueMapper;

    private final StatsMapper statsMapper;

    private final ImportService importService;

    public QualityReport report(String taskId) {
        if (taskId == null || taskId.trim().isEmpty()) {
            throw new BizException(400, "taskId 不能为空");
        }
        ImportTaskDetail task = importService.getTask(taskId);
        List<IssueTypeCount> issueCounts = statsMapper.issueTypeCounts(taskId);
        List<DataQualityIssue> recentIssues = issueMapper.selectList(Wrappers.<DataQualityIssue>lambdaQuery()
                .eq(DataQualityIssue::getTaskId, taskId)
                .orderByDesc(DataQualityIssue::getId)
                .last("LIMIT 20"));
        return new QualityReport(task, issueCounts, recentIssues);
    }

    public Page<DataQualityIssue> issues(String taskId, long page, long size) {
        boolean hasTask = taskId != null && !taskId.trim().isEmpty();
        return issueMapper.selectPage(new Page<DataQualityIssue>(page, size),
                Wrappers.<DataQualityIssue>lambdaQuery()
                        .eq(hasTask, DataQualityIssue::getTaskId, taskId)
                        .orderByDesc(DataQualityIssue::getId));
    }
}
