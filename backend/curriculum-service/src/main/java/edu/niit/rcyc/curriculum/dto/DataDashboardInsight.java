package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import java.util.List;

/**
 * data-service 看板洞察中与建议生成相关的重点岗位明细。
 */
@Data
public class DataDashboardInsight {

    private List<TopJobDetail> topJobDetails;

    @Data
    public static class TopJobDetail {

        private String name;

        private Long count;

        private String coreSkills;

        private Double share;

        private String level;
    }
}
