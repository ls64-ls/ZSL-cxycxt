package edu.niit.rcyc.curriculum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.dto.ProjectCaseRequest;
import edu.niit.rcyc.curriculum.entity.ProjectCase;
import edu.niit.rcyc.curriculum.mapper.ProjectCaseMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectCaseService {

    private final ProjectCaseMapper projectCaseMapper;

    public ProjectCaseService(ProjectCaseMapper projectCaseMapper) {
        this.projectCaseMapper = projectCaseMapper;
    }

    public List<ProjectCase> list(Long courseId) {
        LambdaQueryWrapper<ProjectCase> wrapper = new LambdaQueryWrapper<ProjectCase>();
        if (courseId != null) {
            wrapper.eq(ProjectCase::getCourseId, courseId);
        }
        wrapper.orderByAsc(ProjectCase::getId);
        return projectCaseMapper.selectList(wrapper);
    }

    public ProjectCase create(ProjectCaseRequest request) {
        ProjectCase projectCase = new ProjectCase();
        applyRequest(projectCase, request);
        projectCaseMapper.insert(projectCase);
        return projectCaseMapper.selectById(projectCase.getId());
    }

    public ProjectCase update(Long id, ProjectCaseRequest request) {
        ProjectCase existing = projectCaseMapper.selectById(id);
        if (existing == null) {
            throw new BizException(404, "项目案例不存在: " + id);
        }
        applyRequest(existing, request);
        projectCaseMapper.updateById(existing);
        return projectCaseMapper.selectById(id);
    }

    public void delete(Long id) {
        if (projectCaseMapper.selectById(id) == null) {
            throw new BizException(404, "项目案例不存在: " + id);
        }
        projectCaseMapper.deleteById(id);
    }

    private void applyRequest(ProjectCase projectCase, ProjectCaseRequest request) {
        projectCase.setCaseName(request.getCaseName().trim());
        projectCase.setCourseId(request.getCourseId());
        projectCase.setDifficulty(request.getDifficulty());
        projectCase.setResourceUrl(request.getResourceUrl());
        projectCase.setDescription(request.getDescription());
    }
}
