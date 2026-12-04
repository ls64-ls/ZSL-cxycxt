package edu.niit.rcyc.ai.controller;

import java.util.List;

import edu.niit.rcyc.ai.common.ApiResponse;
import edu.niit.rcyc.ai.common.RoleGuard;
import edu.niit.rcyc.ai.dto.LlmModelRequest;
import edu.niit.rcyc.ai.dto.LlmModelView;
import edu.niit.rcyc.ai.service.LlmModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 大模型配置：模型接入列表与增删改、切换当前模型。
 */
@RestController
@RequestMapping("/api/v1/ai/llm/models")
@RequiredArgsConstructor
public class LlmModelController {

    private final LlmModelService llmModelService;

    @GetMapping
    public ApiResponse<List<LlmModelView>> list() {
        return ApiResponse.ok(llmModelService.listModels());
    }

    @PostMapping
    public ApiResponse<LlmModelView> create(@RequestBody(required = false) LlmModelRequest request,
                                            @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(llmModelService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<LlmModelView> update(@PathVariable("id") Long id,
                                            @RequestBody(required = false) LlmModelRequest request,
                                            @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(llmModelService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
                                    @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.SYS_ADMIN);
        llmModelService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/activate")
    public ApiResponse<LlmModelView> activate(@PathVariable("id") Long id,
                                              @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(llmModelService.activate(id));
    }
}
