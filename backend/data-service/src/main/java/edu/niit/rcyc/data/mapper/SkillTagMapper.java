package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.SkillTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SkillTagMapper extends BaseMapper<SkillTag> {

    @Update({"<script>",
            "UPDATE skill_tag SET first_seen_at = #{time} WHERE first_seen_at IS NULL AND id IN",
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
            "</script>"})
    int markFirstSeen(@Param("ids") List<Long> ids, @Param("time") LocalDateTime time);
}
