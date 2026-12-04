package edu.niit.rcyc.ai.client;

import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.dto.AuditRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user-service")
public interface UserAuditClient {

    @PostMapping("/api/v1/internal/audit")
    ApiResponse<Void> audit(@RequestHeader("X-Internal-Token") String internalToken,
                            @RequestBody AuditRequest request);
}
