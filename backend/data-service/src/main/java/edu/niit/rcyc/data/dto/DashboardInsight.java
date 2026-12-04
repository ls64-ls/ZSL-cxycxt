package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 看板增强指标：AI 岗位占比与结构、新兴技能、重点岗位明细。
 * 所有数字均由当期岗位样本实时统计，不使用演示数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardInsight {

    private long aiJobCount;

    private double aiJobRatio;

    private List<Segment> aiStructure;

    private List<SkillGrowth> emergingSkills;

    private List<TopJobDetail> topJobDetails;

    private String latestUpdatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Segment {

        private String name;

        private long count;

        private double ratio;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillGrowth {

        private String name;

        private long recentCount;

        private long previousCount;

        private Double growthRate;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopJobDetail {

        private String name;

        private long count;

        private String coreSkills;

        private double share;

        private String level;
    }
}
