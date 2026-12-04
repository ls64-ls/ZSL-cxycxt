package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.RoleGuard;
import edu.niit.rcyc.curriculum.dto.ProjectCaseRequest;
import edu.niit.rcyc.curriculum.entity.ProjectCase;
import edu.niit.rcyc.curriculum.service.ProjectCaseService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/curriculum/project-cases")
public class ProjectCaseController {

    private final ProjectCaseService projectCaseService;

    public ProjectCaseController(ProjectCaseService projectCaseService) {
        this.projectCaseService = projectCaseService;
    }

    @GetMapping
    public ApiResponse<List<ProjectCase>> list(
            @RequestParam(value = "courseId", required = false) Long courseId) {
        return ApiResponse.ok(projectCaseService.list(courseId));
    }

    @PostMapping
    public ApiResponse<ProjectCase> create(@Valid @RequestBody ProjectCaseRequest request,
                                           @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(projectCaseService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProjectCase> update(@PathVariable("id") Long id,
                                           @Valid @RequestBody ProjectCaseRequest request,
                                           @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(projectCaseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
                                    @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        projectCaseService.delete(id);
        return ApiResponse.ok();
    }
}
