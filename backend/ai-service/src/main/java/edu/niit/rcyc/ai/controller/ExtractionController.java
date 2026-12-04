package edu.niit.rcyc.ai.controller;

import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.common.PageResponse;
import edu.niit.rcyc.ai.dto.ExtractRequest;
import edu.niit.rcyc.ai.dto.ExtractionResponse;
import edu.niit.rcyc.ai.dto.ExtractionView;
import edu.niit.rcyc.ai.service.ExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class ExtractionController {

    private final ExtractionService extractionService;

    @PostMapping("/extract")
    public ApiResponse<ExtractionResponse> extract(
            @RequestBody(required = false) ExtractRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Username", required = false) String username) {
        String jobDescription = request == null ? null : request.getJobDescription();
        Long jobId = request == null ? null : request.getJobId();
        return ApiResponse.ok(extractionService.extractForApi(jobDescription, jobId, userId, username));
    }

    @GetMapping("/extractions")
    public ApiResponse<PageResponse<ExtractionView>> list(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return ApiResponse.ok(extractionService.page(page, size, keyword));
    }

    @GetMapping("/extractions/{jobId}")
    public ApiResponse<ExtractionView> getByJobId(@PathVariable("jobId") Long jobId) {
        return ApiResponse.ok(extractionService.getByJobId(jobId));
    }
}
