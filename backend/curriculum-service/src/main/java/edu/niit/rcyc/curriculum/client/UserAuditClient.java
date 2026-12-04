package edu.niit.rcyc.curriculum.client;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.dto.AuditRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user-service", path = "/api/v1/internal")
public interface UserAuditClient {

    @PostMapping("/audit")
    ApiResponse<Void> audit(@RequestHeader("X-Internal-Token") String internalToken,
                            @RequestBody AuditRequest request);
}
