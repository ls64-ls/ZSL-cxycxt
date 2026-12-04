package edu.niit.rcyc.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.user.common.ApiResponse;
import edu.niit.rcyc.user.common.RoleGuard;
import edu.niit.rcyc.user.entity.SysAuditLog;
import edu.niit.rcyc.user.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/logs")
    public ApiResponse<Page<SysAuditLog>> logs(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String username,
                                               @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.require(roles, "SYS_ADMIN", "AUDITOR", "SEC_ADMIN");
        return ApiResponse.ok(auditService.pageLogs(page, size, username));
    }
}
