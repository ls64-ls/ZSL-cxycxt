package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.common.PageResult;
import edu.niit.rcyc.curriculum.common.RequestIdentity;
import edu.niit.rcyc.curriculum.common.RoleGuard;
import edu.niit.rcyc.curriculum.dto.AdviceApproveRequest;
import edu.niit.rcyc.curriculum.dto.AdviceCreateRequest;
import edu.niit.rcyc.curriculum.entity.MajorAdjustmentAdvice;
import edu.niit.rcyc.curriculum.service.AdviceExportService;
import edu.niit.rcyc.curriculum.service.AdviceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/v1/curriculum/advice")
public class AdviceController {

    private static final String DOCX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private static final DateTimeFormatter FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AdviceService adviceService;

    private final AdviceExportService adviceExportService;

    public AdviceController(AdviceService adviceService, AdviceExportService adviceExportService) {
        this.adviceService = adviceService;
        this.adviceExportService = adviceExportService;
    }

    @GetMapping
    public ApiResponse<PageResult<MajorAdjustmentAdvice>> page(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "status", required = false) String status) {
        return ApiResponse.ok(adviceService.page(page, size, status));
    }

    @PostMapping
    public ApiResponse<MajorAdjustmentAdvice> create(@Valid @RequestBody AdviceCreateRequest request,
                                                     HttpServletRequest httpRequest) {
        RoleGuard.requireAnyRole(RequestIdentity.roles(httpRequest), RoleGuard.TEACHER, RoleGuard.MAJOR_LEADER);
        Long submitterId = RequestIdentity.userId(httpRequest);
        String submitterName = RequestIdentity.username(httpRequest);
        String ip = RequestIdentity.clientIp(httpRequest);
        return ApiResponse.ok(adviceService.create(request, submitterId, submitterName, ip));
    }

    @GetMapping("/{id}")
    public ApiResponse<MajorAdjustmentAdvice> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(adviceService.getById(id));
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<MajorAdjustmentAdvice> approve(@PathVariable("id") Long id,
                                                      @Valid @RequestBody AdviceApproveRequest request,
                                                      HttpServletRequest httpRequest) {
        RoleGuard.requireAnyRole(RequestIdentity.roles(httpRequest), RoleGuard.MAJOR_LEADER);
        Long approverId = RequestIdentity.userId(httpRequest);
        String approverName = RequestIdentity.username(httpRequest);
        String ip = RequestIdentity.clientIp(httpRequest);
        return ApiResponse.ok(adviceService.approve(id, request, approverId, approverName, ip));
    }

    @GetMapping("/export")
    public void export(@RequestParam(value = "format", defaultValue = "docx") String format,
                       @RequestParam(value = "status", required = false) String status,
                       HttpServletResponse response) throws IOException {
        List<MajorAdjustmentAdvice> advices = adviceService.listForExport(status);
        LocalDateTime generatedAt = LocalDateTime.now();
        byte[] content;
        String filename;
        if ("docx".equalsIgnoreCase(format)) {
            content = adviceExportService.toWord(advices, generatedAt);
            filename = "专业调整建议报告_" + FILE_TIME_FORMATTER.format(generatedAt) + ".docx";
            response.setContentType(DOCX_CONTENT_TYPE);
        } else if ("pdf".equalsIgnoreCase(format)) {
            content = adviceExportService.toPdf(advices, generatedAt);
            filename = "专业调整建议报告_" + FILE_TIME_FORMATTER.format(generatedAt) + ".pdf";
            response.setContentType(PDF_CONTENT_TYPE);
        } else {
            throw new BizException(400, "不支持的导出格式: " + format + "，仅支持 docx 或 pdf");
        }

        String encodedName = URLEncoder.encode(filename, "UTF-8").replace("+", "%20");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName);
        response.setContentLengthLong(content.length);
        response.getOutputStream().write(content);
        response.flushBuffer();
    }
}
