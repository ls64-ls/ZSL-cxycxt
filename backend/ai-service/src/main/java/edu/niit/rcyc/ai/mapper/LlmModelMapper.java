package edu.niit.rcyc.ai.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.ai.entity.LlmModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LlmModelMapper extends BaseMapper<LlmModel> {

    /** 按模型标识统计起始时间之后的抽取调用次数。 */
    @Select("SELECT model_name AS modelName, COUNT(*) AS total FROM extraction_result "
            + "WHERE model_name IS NOT NULL AND created_at >= #{start} GROUP BY model_name")
    List<Map<String, Object>> countByModelSince(@Param("start") LocalDateTime start);
}
