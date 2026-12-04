package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import java.util.List;

/**
 * 调用 ai-service 生成专业调整建议的请求体。
 */
// Implements: [REQ-47] [AC-AI-08]
@Data
public class AiAdjustmentRequest {

    private List<String> recommendedTypes;

    private String notes;

    private List<JobItem> jobs;

    private CourseSystem courseSystem;

    @Data
    public static class JobItem {

        private String jobId;

        private String jobName;

        private String jd;

        private List<String> skills;
    }

    @Data
    public static class CourseSystem {

        private String courseSystemId;

        private String majorName;

        private String remark;

        private List<CourseItem> courses;
    }

    @Data
    public static class CourseItem {

        private String courseId;

        private String courseName;

        private String outline;

        private String positioning;

        private List<SkillPoint> skillPoints;
    }

    @Data
    public static class SkillPoint {

        private String spId;

        private String spName;

        private String goal;

        private List<String> skills;
    }
}
