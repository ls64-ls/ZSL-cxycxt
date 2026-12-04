package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.RoleGuard;
import edu.niit.rcyc.curriculum.dto.KnowledgePointRequest;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import edu.niit.rcyc.curriculum.service.KnowledgePointService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/curriculum/knowledge-points")
public class KnowledgePointController {

    private final KnowledgePointService knowledgePointService;

    public KnowledgePointController(KnowledgePointService knowledgePointService) {
        this.knowledgePointService = knowledgePointService;
    }

    @GetMapping
    public ApiResponse<List<KnowledgePoint>> list(
            @RequestParam(value = "type", required = false) String type) {
        return ApiResponse.ok(knowledgePointService.list(type));
    }

    @PostMapping
    public ApiResponse<KnowledgePoint> create(@Valid @RequestBody KnowledgePointRequest request,
                                              @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(knowledgePointService.create(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
                                    @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        knowledgePointService.delete(id);
        return ApiResponse.ok();
    }
}
