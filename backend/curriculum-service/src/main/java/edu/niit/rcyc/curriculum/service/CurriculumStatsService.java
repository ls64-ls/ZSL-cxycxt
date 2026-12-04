package edu.niit.rcyc.curriculum.service;

import edu.niit.rcyc.curriculum.common.AdviceStateMachine;
import edu.niit.rcyc.curriculum.dto.CurriculumStatsVO;
import edu.niit.rcyc.curriculum.mapper.CourseMapper;
import edu.niit.rcyc.curriculum.mapper.KnowledgePointMapper;
import edu.niit.rcyc.curriculum.mapper.ProjectCaseMapper;
import org.springframework.stereotype.Service;

@Service
public class CurriculumStatsService {

    private final CourseMapper courseMapper;

    private final KnowledgePointMapper knowledgePointMapper;

    private final ProjectCaseMapper projectCaseMapper;

    private final AdviceService adviceService;

    public CurriculumStatsService(CourseMapper courseMapper,
                                  KnowledgePointMapper knowledgePointMapper,
                                  ProjectCaseMapper projectCaseMapper,
                                  AdviceService adviceService) {
        this.courseMapper = courseMapper;
        this.knowledgePointMapper = knowledgePointMapper;
        this.projectCaseMapper = projectCaseMapper;
        this.adviceService = adviceService;
    }

    public CurriculumStatsVO stats() {
        CurriculumStatsVO vo = new CurriculumStatsVO();
        vo.setCourseCount(courseMapper.selectCount(null));
        vo.setKnowledgePointCount(knowledgePointMapper.selectCount(null));
        vo.setProjectCaseCount(projectCaseMapper.selectCount(null));
        long pending = adviceService.countByStatus(AdviceStateMachine.PENDING);
        long approved = adviceService.countByStatus(AdviceStateMachine.APPROVED);
        long rejected = adviceService.countByStatus(AdviceStateMachine.REJECTED);
        vo.setAdvicePending(pending);
        vo.setAdviceApproved(approved);
        vo.setAdviceRejected(rejected);
        vo.setAdviceTotal(pending + approved + rejected);
        return vo;
    }
}
