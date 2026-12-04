package edu.niit.rcyc.curriculum.service;

import edu.niit.rcyc.curriculum.client.UserAuditClient;
import edu.niit.rcyc.curriculum.dto.AuditRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 审计写入 user-service。失败时记录 error 日志，不阻断主流程。
 */
@Slf4j
@Service
public class AuditService {

    private final UserAuditClient userAuditClient;

    @Value("${rcyc.internal.token:rcyc-internal-2024}")
    private String internalToken;

    public AuditService(UserAuditClient userAuditClient) {
        this.userAuditClient = userAuditClient;
    }

    public void record(Long userId, String username, String action, String target,
                       String result, String ip, String detail) {
        AuditRequest request = new AuditRequest(userId, username, action, target, result, ip, detail);
        try {
            userAuditClient.audit(internalToken, request);
        } catch (Exception ex) {
            log.error("审计写入失败 action={}, target={}, userId={}, username={}",
                    action, target, userId, username, ex);
        }
    }
}
