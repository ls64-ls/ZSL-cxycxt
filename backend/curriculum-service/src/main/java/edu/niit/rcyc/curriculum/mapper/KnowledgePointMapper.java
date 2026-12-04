package edu.niit.rcyc.curriculum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.curriculum.entity.KnowledgePoint;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface KnowledgePointMapper extends BaseMapper<KnowledgePoint> {

    @Select("SELECT kp.* FROM knowledge_point kp "
            + "INNER JOIN course_knowledge_point ckp ON ckp.point_id = kp.id "
            + "WHERE ckp.course_id = #{courseId} ORDER BY kp.id")
    List<KnowledgePoint> selectByCourseId(@Param("courseId") Long courseId);
}
