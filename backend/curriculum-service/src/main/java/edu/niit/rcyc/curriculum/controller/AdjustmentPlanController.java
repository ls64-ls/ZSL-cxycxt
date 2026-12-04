package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.common.RequestIdentity;
import edu.niit.rcyc.curriculum.common.RoleGuard;
import edu.niit.rcyc.curriculum.dto.AdjustmentItemView;
import edu.niit.rcyc.curriculum.dto.AdjustmentPlanView;
import edu.niit.rcyc.curriculum.service.AdjustmentPlanService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/curriculum/adjustments")
public class AdjustmentPlanController {

    private final AdjustmentPlanService adjustmentPlanService;

    public AdjustmentPlanController(AdjustmentPlanService adjustmentPlanService) {
        this.adjustmentPlanService = adjustmentPlanService;
    }

    @GetMapping("/plan")
    public ApiResponse<AdjustmentPlanView> plan(
            @RequestParam(value = "regenerate", defaultValue = "false") boolean regenerate) {
        return ApiResponse.ok(adjustmentPlanService.getPlan(regenerate));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdjustmentItemView> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(adjustmentPlanService.getItem(id));
    }

    @PostMapping("/{id}/adopt")
    public ApiResponse<AdjustmentItemView> adopt(@PathVariable("id") Long id, HttpServletRequest httpRequest) {
        RoleGuard.requireAnyRole(RequestIdentity.roles(httpRequest),
                RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN);
        Long userId = RequestIdentity.userId(httpRequest);
        String username = RequestIdentity.username(httpRequest);
        String ip = RequestIdentity.clientIp(httpRequest);
        return ApiResponse.ok(adjustmentPlanService.adopt(id, userId, username, ip));
    }
}
