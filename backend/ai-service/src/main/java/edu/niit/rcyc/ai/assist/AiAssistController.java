package edu.niit.rcyc.ai.assist;

import edu.niit.rcyc.ai.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 辅助能力接口：公司行业识别、导入字段映射、专业调整建议。
 */
// Implements: [AC-AI-06] [AC-AI-07] [AC-AI-08]
@RestController
@RequestMapping("/api/v1/ai/assist")
@RequiredArgsConstructor
public class AiAssistController {

    private final CompanyClassifyService companyClassifyService;

    private final FieldMappingService fieldMappingService;

    private final AdjustmentSuggestionService adjustmentSuggestionService;

    @PostMapping("/companies/classify")
    public ApiResponse<CompanyClassifyResponse> classifyCompanies(
            @RequestBody(required = false) CompanyClassifyRequest request) {
        return ApiResponse.ok(companyClassifyService.classify(request));
    }

    @PostMapping("/import/mapping")
    public ApiResponse<FieldMappingResponse> mapImportFields(
            @RequestBody(required = false) FieldMappingRequest request) {
        return ApiResponse.ok(fieldMappingService.map(request));
    }

    @PostMapping("/adjustments/generate")
    public ApiResponse<AdjustmentGenerateResponse> generateAdjustments(
            @RequestBody(required = false) AdjustmentGenerateRequest request) {
        return ApiResponse.ok(adjustmentSuggestionService.generate(request));
    }
}
