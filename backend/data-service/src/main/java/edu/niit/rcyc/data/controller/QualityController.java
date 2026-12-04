package edu.niit.rcyc.data.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.dto.QualityReport;
import edu.niit.rcyc.data.entity.DataQualityIssue;
import edu.niit.rcyc.data.service.QualityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/data/quality")
@RequiredArgsConstructor
public class QualityController {

    private final QualityService qualityService;

    @GetMapping("/report")
    public ApiResponse<QualityReport> report(@RequestParam("taskId") String taskId) {
        return ApiResponse.ok(qualityService.report(taskId));
    }

    @GetMapping("/issues")
    public ApiResponse<Page<DataQualityIssue>> issues(@RequestParam(required = false) String taskId,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(qualityService.issues(taskId, page, size));
    }
}
