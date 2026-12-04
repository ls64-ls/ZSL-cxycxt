package edu.niit.rcyc.data.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.entity.ReportTask;
import edu.niit.rcyc.data.service.ReportService;
import edu.niit.rcyc.data.service.ReportTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/data/reports")
@RequiredArgsConstructor
public class ReportController {

    private static final String REPORT_TITLE = "长三角软件服务业人才需求年度分析报告";

    private static final MediaType DOCX_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private static final MediaType XLSX_TYPE = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;

    private final ReportTaskService reportTaskService;

    @GetMapping("/annual")
    public ResponseEntity<byte[]> annual(@RequestParam(defaultValue = "docx") String format,
                                         @RequestParam(required = false) Integer year) {
        if (!"docx".equalsIgnoreCase(format) && !"pdf".equalsIgnoreCase(format)) {
            throw new BizException(422, "format 仅支持 docx 或 pdf");
        }
        int targetYear = year == null ? LocalDate.now().getYear() : year;
        boolean pdf = "pdf".equalsIgnoreCase(format);
        byte[] content = pdf ? reportService.buildPdf(targetYear) : reportService.buildDocx(targetYear);
        String fileName = REPORT_TITLE + "-" + targetYear + (pdf ? ".pdf" : ".docx");
        return download(content, fileName, pdf ? MediaType.APPLICATION_PDF : DOCX_TYPE);
    }

    @GetMapping("/annual/excel")
    public ResponseEntity<byte[]> annualExcel(@RequestParam(required = false) Integer year) {
        int targetYear = year == null ? LocalDate.now().getYear() : year;
        byte[] content = reportService.buildExcel(targetYear);
        return download(content, REPORT_TITLE + "-" + targetYear + ".xlsx", XLSX_TYPE);
    }

    @PostMapping("/async")
    public ApiResponse<ReportTask> submitAsync(@RequestParam(defaultValue = "docx") String format,
                                               @RequestParam(required = false) Integer year,
                                               @RequestHeader(value = "X-Username", required = false) String username) {
        return ApiResponse.ok(reportTaskService.submit(format, year, username));
    }

    @GetMapping("/tasks")
    public ApiResponse<Page<ReportTask>> tasks(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(reportTaskService.page(page, size));
    }

    @GetMapping("/async/{taskId}")
    public ApiResponse<ReportTask> asyncStatus(@PathVariable("taskId") String taskId) {
        return ApiResponse.ok(reportTaskService.get(taskId));
    }

    @GetMapping("/async/{taskId}/download")
    public ResponseEntity<byte[]> downloadAsync(@PathVariable("taskId") String taskId) {
        ReportTask task = reportTaskService.get(taskId);
        byte[] content = reportTaskService.readFile(task);
        MediaType mediaType = DOCX_TYPE;
        String extension = ".docx";
        if ("ANNUAL_PDF".equals(task.getReportType())) {
            mediaType = MediaType.APPLICATION_PDF;
            extension = ".pdf";
        } else if ("ANNUAL_EXCEL".equals(task.getReportType())) {
            mediaType = XLSX_TYPE;
            extension = ".xlsx";
        }
        String fileName = REPORT_TITLE + "-" + task.getReportYear() + extension;
        return download(content, fileName, mediaType);
    }

    private ResponseEntity<byte[]> download(byte[] content, String fileName, MediaType mediaType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentLength(content.length);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + asciiFileName(fileName, mediaType) + "\"; filename*=UTF-8''"
                        + encode(fileName));
        return new ResponseEntity<byte[]>(content, headers, HttpStatus.OK);
    }

    private String asciiFileName(String fileName, MediaType mediaType) {
        String extension = mediaType.equals(MediaType.APPLICATION_PDF) ? ".pdf" : ".docx";
        if (XLSX_TYPE.equals(mediaType)) {
            extension = ".xlsx";
        }
        return "annual-report" + extension;
    }

    private String encode(String fileName) {
        try {
            return URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new BizException(500, "文件名编码失败", e);
        }
    }
}
