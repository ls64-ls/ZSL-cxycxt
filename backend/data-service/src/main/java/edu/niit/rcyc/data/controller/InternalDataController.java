package edu.niit.rcyc.data.controller;

import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.dto.JobInternalVO;
import edu.niit.rcyc.data.dto.MonthCount;
import edu.niit.rcyc.data.service.JobService;
import edu.niit.rcyc.data.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/v1/data/internal")
@RequiredArgsConstructor
public class InternalDataController {

    private final JobService jobService;

    private final StatsService statsService;

    @GetMapping("/jobs/{id}")
    public ApiResponse<JobInternalVO> job(@PathVariable("id") Long id) {
        return ApiResponse.ok(jobService.internal(id));
    }

    @PostMapping("/jobs/{id}/extracted")
    public ApiResponse<Boolean> extracted(@PathVariable("id") Long id) {
        jobService.markExtracted(id);
        return ApiResponse.ok(Boolean.TRUE);
    }

    @GetMapping("/monthly-stats")
    public ApiResponse<List<MonthCount>> monthlyStats(@RequestParam(required = false) String region,
                                                     @RequestParam(defaultValue = "12") int months) {
        return ApiResponse.ok(statsService.monthlyStats(region, months));
    }

    @PostMapping("/jobs/reindex")
    public ApiResponse<Object> reindex() {
        int indexed = jobService.reindex();
        return ApiResponse.ok(Collections.singletonMap("indexed", indexed));
    }
}
