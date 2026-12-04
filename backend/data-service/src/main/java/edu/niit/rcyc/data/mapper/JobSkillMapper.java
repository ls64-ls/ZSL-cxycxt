package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.JobSkill;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface JobSkillMapper extends BaseMapper<JobSkill> {

    @Insert({"<script>",
            "INSERT IGNORE INTO job_skill (job_id, skill_tag_id) VALUES",
            "<foreach collection='list' item='it' separator=','>",
            "(#{it.jobId}, #{it.skillTagId})",
            "</foreach>",
            "</script>"})
    int insertIgnoreBatch(@Param("list") List<JobSkill> list);

    @Select("SELECT st.tag_name FROM job_skill js JOIN skill_tag st ON st.id = js.skill_tag_id " +
            "WHERE js.job_id = #{jobId} ORDER BY st.tag_name")
    List<String> selectSkillNames(@Param("jobId") Long jobId);
}
