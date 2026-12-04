package edu.niit.rcyc.data.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.DashboardInsight;
import edu.niit.rcyc.data.dto.DashboardStats;
import edu.niit.rcyc.data.dto.ExtractionProgress;
import edu.niit.rcyc.data.dto.JobDetailVO;
import edu.niit.rcyc.data.dto.MonthCount;
import edu.niit.rcyc.data.dto.SearchResult;
import edu.niit.rcyc.data.dto.SemanticSearchRequest;
import edu.niit.rcyc.data.dto.SkillHeat;
import edu.niit.rcyc.data.entity.DataSourceTrace;
import edu.niit.rcyc.data.entity.JobSample;
import edu.niit.rcyc.data.service.JobService;
import edu.niit.rcyc.data.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/data/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    private final StatsService statsService;

    @GetMapping
    public ApiResponse<Page<JobSample>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end,
            @RequestParam(required = false) Integer minSalary,
            @RequestParam(required = false) Integer maxSalary) {
        return ApiResponse.ok(jobService.page(page, size, region, city, skill, keyword,
                start, end, minSalary, maxSalary));
    }

    @GetMapping("/extraction-progress")
    public ApiResponse<ExtractionProgress> extractionProgress() {
        return ApiResponse.ok(jobService.extractionProgress());
    }

    @GetMapping("/stats")
    public ApiResponse<DashboardStats> stats(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end) {
        return ApiResponse.ok(statsService.dashboard(region, start, end));
    }

    @GetMapping("/skills/heat")
    public ApiResponse<List<SkillHeat>> skillHeat(@RequestParam(defaultValue = "30") int limit) {
        return ApiResponse.ok(statsService.skillHeat(limit));
    }

    @GetMapping("/insights")
    public ApiResponse<DashboardInsight> insights(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end) {
        return ApiResponse.ok(statsService.insights(region, start, end));
    }

    @GetMapping("/updated-at")
    public ApiResponse<String> updatedAt() {
        return ApiResponse.ok(statsService.latestUpdatedAt());
    }

    @GetMapping("/monthly-stats")
    public ApiResponse<List<MonthCount>> monthlyStats(@RequestParam(required = false) String region,
                                                     @RequestParam(defaultValue = "12") int months) {
        return ApiResponse.ok(statsService.monthlyStats(region, months));
    }

    @PostMapping("/reindex")
    public ApiResponse<Map<String, Integer>> reindex() {
        return ApiResponse.ok(Collections.singletonMap("indexed", jobService.reindex()));
    }

    @GetMapping("/search")
    public ApiResponse<SearchResult> search(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String region,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(jobService.search(keyword, region, page, size));
    }

    @PostMapping("/semantic-search")
    public ApiResponse<SearchResult> semanticSearch(@RequestBody SemanticSearchRequest request) {
        if (request == null) {
            throw new BizException(400, "请求体不能为空");
        }
        return ApiResponse.ok(jobService.semanticSearch(request.getQuery(), request.getRegion(),
                request.getSize() == null ? 10 : request.getSize()));
    }

    @GetMapping("/{id}")
    public ApiResponse<JobDetailVO> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(jobService.detail(id));
    }

    @GetMapping("/{id}/similar")
    public ApiResponse<SearchResult> similar(@PathVariable("id") Long id,
                                             @RequestParam(defaultValue = "5") int size) {
        return ApiResponse.ok(jobService.similarJobs(id, size));
    }

    @GetMapping("/{id}/trace")
    public ApiResponse<List<DataSourceTrace>> trace(@PathVariable("id") Long id) {
        return ApiResponse.ok(jobService.traces(id));
    }
}
