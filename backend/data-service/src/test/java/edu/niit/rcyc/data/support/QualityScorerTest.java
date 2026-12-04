package edu.niit.rcyc.data.support;

import edu.niit.rcyc.data.entity.JobSample;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("质量评分 QualityScorer")
class QualityScorerTest {

    @Test
    @DisplayName("AC-DATA-02 完整数据质量评分为 100 分")
    void acData02CompleteDataScores100() {
        QualityScorer.Result result = QualityScorer.evaluate(completeJob());
        assertEquals(100, result.getScore());
        assertTrue(result.getIssues().isEmpty());
    }

    @Test
    @DisplayName("AC-DATA-02 缺失企业名称与岗位名称扣分并产生 MISSING 问题")
    void acData02MissingCompanyAndTitleProducesMissing() {
        JobSample job = completeJob();
        job.setCompanyName(null);
        job.setJobTitle("  ");
        QualityScorer.Result result = QualityScorer.evaluate(job);
        assertEquals(70, result.getScore());
        long missing = result.getIssues().stream()
                .filter(issue -> QualityIssueType.MISSING.equals(issue.getType()))
                .count();
        assertEquals(2L, missing);
    }

    @Test
    @DisplayName("AC-DATA-03 薪资下限大于上限产生 ABNORMAL 问题")
    void acData03SalaryInversionProducesAbnormal() {
        JobSample job = completeJob();
        job.setSalaryMin(30);
        job.setSalaryMax(20);
        QualityScorer.Result result = QualityScorer.evaluate(job);
        assertTrue(result.getIssues().stream()
                .anyMatch(issue -> QualityIssueType.ABNORMAL.equals(issue.getType())));
    }

    private JobSample completeJob() {
        return JobSample.builder()
                .jobTitle("Java 开发工程师")
                .companyName("南京某软件有限公司")
                .region("江苏")
                .salaryMin(15)
                .salaryMax(25)
                .skillsRequired("熟悉 Java、Spring Boot")
                .description("负责企业级应用开发")
                .sourceUrl("import://IMP-20240101000000-0001#row2")
                .build();
    }
}
