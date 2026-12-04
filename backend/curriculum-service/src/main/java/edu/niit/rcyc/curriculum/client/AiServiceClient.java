package edu.niit.rcyc.curriculum.client;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.dto.AiAdjustmentRequest;
import edu.niit.rcyc.curriculum.dto.AiAdjustmentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 调用 ai-service 的调整建议生成能力。
 */
@FeignClient(name = "ai-service", path = "/api/v1/ai")
public interface AiServiceClient {

    @PostMapping("/assist/adjustments/generate")
    ApiResponse<AiAdjustmentResponse> generateAdjustments(@RequestBody AiAdjustmentRequest request);
}
