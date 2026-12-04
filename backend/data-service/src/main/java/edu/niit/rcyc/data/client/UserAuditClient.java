package edu.niit.rcyc.data.client;

import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.dto.AuditRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user-service")
public interface UserAuditClient {

    @PostMapping("/api/v1/internal/audit")
    ApiResponse<Object> audit(@RequestHeader("X-Internal-Token") String internalToken,
                              @RequestBody AuditRequest request);
}
