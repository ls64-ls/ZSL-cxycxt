package edu.niit.rcyc.curriculum.controller;

import edu.niit.rcyc.curriculum.common.ApiResponse;
import edu.niit.rcyc.curriculum.dto.CurriculumStatsVO;
import edu.niit.rcyc.curriculum.service.CurriculumStatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/curriculum")
public class CurriculumStatsController {

    private final CurriculumStatsService curriculumStatsService;

    public CurriculumStatsController(CurriculumStatsService curriculumStatsService) {
        this.curriculumStatsService = curriculumStatsService;
    }

    @GetMapping("/stats")
    public ApiResponse<CurriculumStatsVO> stats() {
        return ApiResponse.ok(curriculumStatsService.stats());
    }
}
