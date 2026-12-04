package edu.niit.rcyc.data.support;

import edu.niit.rcyc.data.entity.JobSample;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据质量评分（满分 100）：岗位名称 15、企业名称 15、区域非"其他" 10、薪资 15、
 * 技能文本 15、职位描述 15、来源 15。缺失记 MISSING，薪资倒挂记 ABNORMAL（AC-DATA-02/03）。
 */
public final class QualityScorer {

    private QualityScorer() {
    }

    @Getter
    @AllArgsConstructor
    public static class Issue {

        private final String type;

        private final String detail;
    }

    @Getter
    @AllArgsConstructor
    public static class Result {

        private final int score;

        private final List<Issue> issues;
    }

    public static Result evaluate(JobSample job) {
        int score = 0;
        List<Issue> issues = new ArrayList<Issue>();
        if (notBlank(job.getJobTitle())) {
            score += 15;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "岗位名称为空"));
        }
        if (notBlank(job.getCompanyName())) {
            score += 15;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "企业名称为空"));
        }
        if (notBlank(job.getRegion()) && !RegionResolver.OTHER.equals(job.getRegion())) {
            score += 10;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "区域缺失或未识别: " + job.getRegion()));
        }
        if (job.getSalaryMin() != null && job.getSalaryMax() != null) {
            score += 15;
            if (job.getSalaryMin() > job.getSalaryMax()) {
                issues.add(new Issue(QualityIssueType.ABNORMAL,
                        "薪资下限大于上限: min=" + job.getSalaryMin() + ", max=" + job.getSalaryMax()));
            }
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "薪资缺失或无法解析"));
        }
        if (notBlank(job.getSkillsRequired())) {
            score += 15;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "技能要求原文为空"));
        }
        if (notBlank(job.getDescription())) {
            score += 15;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "职位描述为空"));
        }
        if (notBlank(job.getSourceUrl())) {
            score += 15;
        } else {
            issues.add(new Issue(QualityIssueType.MISSING, "来源链接为空"));
        }
        return new Result(score, issues);
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
