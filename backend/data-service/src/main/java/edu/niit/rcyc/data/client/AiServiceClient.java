package edu.niit.rcyc.data.client;

import edu.niit.rcyc.data.common.ApiResponse;
import edu.niit.rcyc.data.dto.AiFieldMappingRequest;
import edu.niit.rcyc.data.dto.AiFieldMappingResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 调用 ai-service 的辅助能力（当前仅使用导入字段映射）。
 */
@FeignClient(name = "ai-service", path = "/api/v1/ai")
public interface AiServiceClient {

    @PostMapping("/assist/import/mapping")
    ApiResponse<AiFieldMappingResponse> mapImportFields(@RequestBody AiFieldMappingRequest request);
}
