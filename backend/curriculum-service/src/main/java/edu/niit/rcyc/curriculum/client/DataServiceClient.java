package edu.niit.rcyc.curriculum.client;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.dto.DataDashboardInsight;
import edu.niit.rcyc.curriculum.dto.DataJobStats;
import edu.niit.rcyc.curriculum.dto.DataSkillHeat;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 读取 data-service 的真实岗位与技能统计，用于生成专业调整建议。
 */
@FeignClient(name = "data-service", path = "/api/v1/data")
public interface DataServiceClient {

    @GetMapping("/jobs/stats")
    ApiResponse<DataJobStats> jobStats();

    @GetMapping("/jobs/skills/heat")
    ApiResponse<List<DataSkillHeat>> skillHeat(@RequestParam("limit") int limit);

    @GetMapping("/jobs/insights")
    ApiResponse<DataDashboardInsight> jobInsights();
}
