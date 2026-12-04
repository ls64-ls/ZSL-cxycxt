package edu.niit.rcyc.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.user.common.ApiResponse;
import edu.niit.rcyc.user.common.RoleGuard;
import edu.niit.rcyc.user.dto.AuditRequest;
import edu.niit.rcyc.user.dto.CreateUserRequest;
import edu.niit.rcyc.user.dto.UpdateRolesRequest;
import edu.niit.rcyc.user.dto.UserView;
import edu.niit.rcyc.user.service.AuditService;
import edu.niit.rcyc.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuditService auditService;

    @GetMapping
    public ApiResponse<Page<UserView>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.require(roles, "SYS_ADMIN");
        return ApiResponse.ok(userService.pageUsers(page, size, keyword));
    }

    @PostMapping
    public ApiResponse<UserView> create(@Valid @RequestBody CreateUserRequest request,
                                        @RequestHeader(value = "X-Roles", required = false) String roles,
                                        @RequestHeader(value = "X-User-Id", required = false) Long actorId,
                                        @RequestHeader(value = "X-Username", required = false) String actorName,
                                        HttpServletRequest httpRequest) {
        RoleGuard.require(roles, "SYS_ADMIN");
        UserView view = userService.createUser(request);
        record("USER_CREATE", "user:" + view.getId(), actorId, actorName, httpRequest);
        return ApiResponse.ok(view);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id,
                                          @RequestParam Integer status,
                                          @RequestHeader(value = "X-Roles", required = false) String roles,
                                          @RequestHeader(value = "X-User-Id", required = false) Long actorId,
                                          @RequestHeader(value = "X-Username", required = false) String actorName,
                                          HttpServletRequest httpRequest) {
        RoleGuard.require(roles, "SYS_ADMIN");
        userService.updateStatus(id, status);
        record("USER_STATUS_UPDATE", "user:" + id, actorId, actorName, httpRequest);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{id}/roles")
    public ApiResponse<UserView> updateRoles(@PathVariable Long id,
                                             @RequestBody UpdateRolesRequest request,
                                             @RequestHeader(value = "X-Roles", required = false) String roles,
                                             @RequestHeader(value = "X-User-Id", required = false) Long actorId,
                                             @RequestHeader(value = "X-Username", required = false) String actorName,
                                             HttpServletRequest httpRequest) {
        RoleGuard.require(roles, "SYS_ADMIN");
        UserView view = userService.updateRoles(id, request.getRoleCodes());
        record("USER_ROLE_UPDATE", "user:" + id, actorId, actorName, httpRequest);
        return ApiResponse.ok(view);
    }

    private void record(String action, String target, Long actorId, String actorName, HttpServletRequest request) {
        AuditRequest audit = new AuditRequest();
        audit.setUserId(actorId);
        audit.setUsername(actorName);
        audit.setAction(action);
        audit.setTarget(target);
        audit.setResult("SUCCESS");
        audit.setIp(request.getRemoteAddr());
        auditService.record(audit);
    }
}
