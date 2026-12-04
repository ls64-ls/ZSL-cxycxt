package edu.niit.rcyc.curriculum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.niit.rcyc.curriculum.common.BizException;
import edu.niit.rcyc.curriculum.dto.KnowledgePointRequest;
import edu.niit.rcyc.curriculum.entity.CourseKnowledgePoint;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import edu.niit.rcyc.curriculum.mapper.CourseKnowledgePointMapper;
import edu.niit.rcyc.curriculum.mapper.KnowledgePointMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class KnowledgePointService {

    private final KnowledgePointMapper knowledgePointMapper;

    private final CourseKnowledgePointMapper courseKnowledgePointMapper;

    public KnowledgePointService(KnowledgePointMapper knowledgePointMapper,
                                 CourseKnowledgePointMapper courseKnowledgePointMapper) {
        this.knowledgePointMapper = knowledgePointMapper;
        this.courseKnowledgePointMapper = courseKnowledgePointMapper;
    }

    public List<KnowledgePoint> list(String type) {
        LambdaQueryWrapper<KnowledgePoint> wrapper = new LambdaQueryWrapper<KnowledgePoint>();
        if (StringUtils.hasText(type)) {
            wrapper.eq(KnowledgePoint::getPointType, type.trim().toUpperCase());
        }
        wrapper.orderByAsc(KnowledgePoint::getId);
        return knowledgePointMapper.selectList(wrapper);
    }

    public KnowledgePoint create(KnowledgePointRequest request) {
        KnowledgePoint point = new KnowledgePoint();
        point.setPointName(request.getPointName().trim());
        point.setPointType(request.getPointType().trim().toUpperCase());
        point.setDescription(request.getDescription());
        knowledgePointMapper.insert(point);
        return knowledgePointMapper.selectById(point.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        KnowledgePoint point = knowledgePointMapper.selectById(id);
        if (point == null) {
            throw new BizException(404, "知识点不存在: " + id);
        }
        courseKnowledgePointMapper.delete(new LambdaQueryWrapper<CourseKnowledgePoint>()
                .eq(CourseKnowledgePoint::getPointId, id));
        knowledgePointMapper.deleteById(id);
    }
}
