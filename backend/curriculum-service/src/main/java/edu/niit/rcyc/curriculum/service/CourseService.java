package edu.niit.rcyc.curriculum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.common.PageResult;
import edu.niit.rcyc.curriculum.dto.CourseRequest;
import edu.niit.rcyc.curriculum.entity.Course;
import edu.niit.rcyc.curriculum.entity.CourseKnowledgePoint;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import edu.niit.rcyc.curriculum.mapper.CourseKnowledgePointMapper;
import edu.niit.rcyc.curriculum.mapper.CourseMapper;
import edu.niit.rcyc.curriculum.mapper.KnowledgePointMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class CourseService {

    private static final int MAX_PAGE_SIZE = 200;

    private final CourseMapper courseMapper;

    private final KnowledgePointMapper knowledgePointMapper;

    private final CourseKnowledgePointMapper courseKnowledgePointMapper;

    public CourseService(CourseMapper courseMapper,
                         KnowledgePointMapper knowledgePointMapper,
                         CourseKnowledgePointMapper courseKnowledgePointMapper) {
        this.courseMapper = courseMapper;
        this.knowledgePointMapper = knowledgePointMapper;
        this.courseKnowledgePointMapper = courseKnowledgePointMapper;
    }

    public PageResult<Course> page(long page, long size, String keyword) {
        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? 10 : Math.min(size, MAX_PAGE_SIZE);
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>();
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(Course::getCourseName, trimmed).or().like(Course::getCourseCode, trimmed));
        }
        wrapper.orderByAsc(Course::getId);
        Page<Course> result = courseMapper.selectPage(new Page<Course>(safePage, safeSize), wrapper);
        return new PageResult<Course>(result.getRecords(), result.getTotal(), safePage, safeSize);
    }

    public List<Course> listAll() {
        return courseMapper.selectList(new LambdaQueryWrapper<Course>().orderByAsc(Course::getId));
    }

    public Course getById(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BizException(404, "课程不存在: " + id);
        }
        return course;
    }

    public Course create(CourseRequest request) {
        if (courseCodeExists(request.getCourseCode(), null)) {
            throw new BizException(400, "课程编码已存在: " + request.getCourseCode());
        }
        Course course = new Course();
        course.setCourseCode(request.getCourseCode().trim());
        course.setCourseName(request.getCourseName().trim());
        course.setCredit(request.getCredit());
        course.setDescription(request.getDescription());
        courseMapper.insert(course);
        return courseMapper.selectById(course.getId());
    }

    public Course update(Long id, CourseRequest request) {
        Course existing = getById(id);
        if (courseCodeExists(request.getCourseCode(), id)) {
            throw new BizException(400, "课程编码已存在: " + request.getCourseCode());
        }
        existing.setCourseCode(request.getCourseCode().trim());
        existing.setCourseName(request.getCourseName().trim());
        existing.setCredit(request.getCredit());
        existing.setDescription(request.getDescription());
        courseMapper.updateById(existing);
        return courseMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getById(id);
        courseKnowledgePointMapper.delete(new LambdaQueryWrapper<CourseKnowledgePoint>()
                .eq(CourseKnowledgePoint::getCourseId, id));
        courseMapper.deleteById(id);
    }

    /**
     * 覆盖式绑定课程与知识技能点。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<KnowledgePoint> bindPoints(Long courseId, List<Long> pointIds) {
        getById(courseId);
        courseKnowledgePointMapper.delete(new LambdaQueryWrapper<CourseKnowledgePoint>()
                .eq(CourseKnowledgePoint::getCourseId, courseId));

        Set<Long> distinctIds = new LinkedHashSet<Long>();
        if (pointIds != null) {
            for (Long pointId : pointIds) {
                if (pointId != null) {
                    distinctIds.add(pointId);
                }
            }
        }
        List<KnowledgePoint> bound = new ArrayList<KnowledgePoint>();
        for (Long pointId : distinctIds) {
            KnowledgePoint point = knowledgePointMapper.selectById(pointId);
            if (point == null) {
                continue;
            }
            CourseKnowledgePoint relation = new CourseKnowledgePoint();
            relation.setCourseId(courseId);
            relation.setPointId(pointId);
            courseKnowledgePointMapper.insert(relation);
            bound.add(point);
        }
        return bound;
    }

    public List<KnowledgePoint> listPoints(Long courseId) {
        getById(courseId);
        return knowledgePointMapper.selectByCourseId(courseId);
    }

    private boolean courseCodeExists(String courseCode, Long excludeId) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getCourseCode, courseCode.trim());
        if (excludeId != null) {
            wrapper.ne(Course::getId, excludeId);
        }
        return courseMapper.selectCount(wrapper) > 0;
    }
}
