package edu.niit.rcyc.curriculum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("course_knowledge_point")
public class CourseKnowledgePoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    private Long pointId;
}
