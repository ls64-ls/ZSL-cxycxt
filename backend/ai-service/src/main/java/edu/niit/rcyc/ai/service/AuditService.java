package edu.niit.rcyc.ai.service;

import edu.niit.rcyc.ai.client.UserAuditClient;
import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.dto.AuditRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final UserAuditClient userAuditClient;

    @Value("${rcyc.internal.token}")
    private String internalToken;

    public void record(Long userId, String username, String action, String target, String result, String detail) {
        AuditRequest request = AuditRequest.builder()
                .userId(userId == null ? 1L : userId)
                .username(username == null || username.trim().isEmpty() ? "ai" : username)
                .action(action)
                .target(target)
                .result(result)
                .ip("127.0.0.1")
                .detail(detail)
                .build();
        try {
            ApiResponse<Void> response = userAuditClient.audit(internalToken, request);
            if (response == null || response.getCode() != 200) {
                log.error("写入审计日志失败: action={}, target={}, response={}", action, target, response);
            }
        } catch (Exception e) {
            log.error("写入审计日志异常: action={}, target={}", action, target, e);
        }
    }
}
