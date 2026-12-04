package edu.niit.rcyc.user.controller;

import edu.niit.rcyc.user.common.ApiResponse;
import edu.niit.rcyc.user.common.BizException;
import edu.niit.rcyc.user.dto.AuditRequest;
import edu.niit.rcyc.user.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal")
@RequiredArgsConstructor
public class InternalAuditController {

    private final AuditService auditService;

    @Value("${security.internal.token}")
    private String internalToken;

    @PostMapping("/audit")
    public ApiResponse<Void> record(@RequestHeader(value = "X-Internal-Token", required = false) String token,
                                    @RequestBody AuditRequest request) {
        if (token == null || !token.equals(internalToken)) {
            throw new BizException(403, "内部接口凭证无效");
        }
        if (request.getAction() == null || request.getAction().trim().isEmpty()) {
            throw new BizException(400, "审计动作不能为空");
        }
        auditService.record(request);
        return ApiResponse.ok(null);
    }
}
