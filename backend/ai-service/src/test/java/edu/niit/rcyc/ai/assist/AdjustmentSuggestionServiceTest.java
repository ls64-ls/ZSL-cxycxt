package edu.niit.rcyc.ai.assist;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdjustmentSuggestionServiceTest {

    private final AdjustmentSuggestionService service = new AdjustmentSuggestionService(null, new ObjectMapper());

    @Test
    @DisplayName("AC-AI-08 无模型回退生成三类建议且每项依据非空")
    void acAi08FallbackGeneratesThreeTypesWithEvidence() {
        AdjustmentGenerateResponse response = service.generate(request());

        assertEquals("rule", response.getProvider());
        assertTrue(response.isFallback());
        assertNotNull(response.getItems());

        Set<String> types = new HashSet<String>();
        for (AdjustmentGenerateResponse.AdjustmentItem item : response.getItems()) {
            types.add(item.getRecommendedType());
            assertNotNull(item.getLevel());
            assertNotNull(item.getTitle());
            assertNotNull(item.getAccordingTo());
            assertFalse(item.getAccordingTo().isEmpty());
            assertTrue(item.getAccordingTo().size() >= 2);
        }
        assertTrue(types.containsAll(Arrays.asList(
                AdjustmentSuggestionService.TYPE_MAJOR,
                AdjustmentSuggestionService.TYPE_COURSE,
                AdjustmentSuggestionService.TYPE_SKILL)));
    }

    private AdjustmentGenerateRequest request() {
        AdjustmentGenerateRequest request = new AdjustmentGenerateRequest();
        request.setRecommendedTypes(Arrays.asList(
                AdjustmentSuggestionService.TYPE_MAJOR,
                AdjustmentSuggestionService.TYPE_COURSE,
                AdjustmentSuggestionService.TYPE_SKILL));
        request.setNotes("依据最近岗位样本生成");

        List<AdjustmentGenerateRequest.JobItem> jobs = new ArrayList<AdjustmentGenerateRequest.JobItem>();
        jobs.add(job("1", "Java 开发工程师", Arrays.asList("Java", "Spring Boot")));
        jobs.add(job("2", "后端开发工程师", Arrays.asList("Java", "MySQL")));
        jobs.add(job("3", "数据开发工程师", Arrays.asList("Python", "Java")));
        request.setJobs(jobs);
        request.setCourseSystem(courseSystem());
        return request;
    }

    private AdjustmentGenerateRequest.JobItem job(String jobId, String jobName, List<String> skills) {
        AdjustmentGenerateRequest.JobItem job = new AdjustmentGenerateRequest.JobItem();
        job.setJobId(jobId);
        job.setJobName(jobName);
        job.setJd(jobName + "，要求掌握 " + String.join("、", skills));
        job.setSkills(skills);
        return job;
    }

    private AdjustmentGenerateRequest.CourseSystem courseSystem() {
        AdjustmentGenerateRequest.SkillPoint skillPoint = new AdjustmentGenerateRequest.SkillPoint();
        skillPoint.setSpId("sp-1");
        skillPoint.setSpName("Java 编程");
        skillPoint.setGoal("掌握 Java 面向对象编程");
        skillPoint.setSkills(Collections.singletonList("Java"));

        AdjustmentGenerateRequest.CourseItem course = new AdjustmentGenerateRequest.CourseItem();
        course.setCourseId("c-1");
        course.setCourseName("Java 程序设计");
        course.setOutline("Java 基础语法与面向对象");
        course.setPositioning("专业核心课");
        course.setSkillPoints(Collections.singletonList(skillPoint));

        AdjustmentGenerateRequest.CourseSystem courseSystem = new AdjustmentGenerateRequest.CourseSystem();
        courseSystem.setCourseSystemId("cs-1");
        courseSystem.setMajorName("软件技术");
        courseSystem.setRemark("现有课程体系");
        courseSystem.setCourses(Collections.singletonList(course));
        return courseSystem;
    }
}
