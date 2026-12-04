package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.PageResult;
import edu.niit.rcyc.curriculum.common.RoleGuard;
import edu.niit.rcyc.curriculum.dto.CourseRequest;
import edu.niit.rcyc.curriculum.dto.PointBindRequest;
import edu.niit.rcyc.curriculum.entity.Course;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import edu.niit.rcyc.curriculum.service.CourseService;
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
@RequestMapping("/api/v1/curriculum/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public ApiResponse<PageResult<Course>> page(@RequestParam(value = "page", defaultValue = "1") long page,
                                                @RequestParam(value = "size", defaultValue = "10") long size,
                                                @RequestParam(value = "keyword", required = false) String keyword) {
        return ApiResponse.ok(courseService.page(page, size, keyword));
    }

    @GetMapping("/all")
    public ApiResponse<List<Course>> all() {
        return ApiResponse.ok(courseService.listAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Course> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(courseService.getById(id));
    }

    @PostMapping
    public ApiResponse<Course> create(@Valid @RequestBody CourseRequest request,
                                      @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(courseService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Course> update(@PathVariable("id") Long id,
                                      @Valid @RequestBody CourseRequest request,
                                      @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(courseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
                                    @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        courseService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/points")
    public ApiResponse<List<KnowledgePoint>> bindPoints(@PathVariable("id") Long id,
                                                        @Valid @RequestBody PointBindRequest request,
                                                        @RequestHeader(value = "X-Roles", required = false) String roles) {
        RoleGuard.requireAnyRole(roles, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        return ApiResponse.ok(courseService.bindPoints(id, request.getPointIds()));
    }

    @GetMapping("/{id}/points")
    public ApiResponse<List<KnowledgePoint>> points(@PathVariable("id") Long id) {
        return ApiResponse.ok(courseService.listPoints(id));
    }
}
