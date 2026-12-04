package edu.niit.rcyc.data.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.dto.AiFieldMappingResponse;
import edu.niit.rcyc.data.dto.ImportTaskDetail;
import edu.niit.rcyc.data.entity.ImportTask;
import edu.niit.rcyc.data.service.ImportMappingService;
import edu.niit.rcyc.data.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/data/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    private final ImportMappingService importMappingService;

    /**
     * 读取上传文件表头并返回字段映射预览（不落库、不创建导入任务）。
     */
    // Implements: [AC-AI-07]
    @PostMapping("/mapping")
    public ApiResponse<AiFieldMappingResponse> mapping(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(importMappingService.preview(file));
    }

    @PostMapping("/jobs")
    public ApiResponse<Map<String, String>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "channel", required = false) String channel,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Username", required = false) String username,
            HttpServletRequest request) {
        String taskId = importService.submit(file, channel, userId, username, clientIp(request));
        Map<String, String> data = new HashMap<String, String>();
        data.put("taskId", taskId);
        return ApiResponse.ok("文件已接收，正在后台处理", data);
    }

    @GetMapping("/tasks/{taskId}")
    public ApiResponse<ImportTaskDetail> task(@PathVariable("taskId") String taskId) {
        return ApiResponse.ok(importService.getTask(taskId));
    }

    @GetMapping("/tasks")
    public ApiResponse<Page<ImportTask>> tasks(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(importService.pageTasks(page, size));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
