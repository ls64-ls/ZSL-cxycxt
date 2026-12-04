package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.DataSourceTrace;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DataSourceTraceMapper extends BaseMapper<DataSourceTrace> {

    @Insert({"<script>",
            "INSERT INTO data_source_trace (job_id, original_url, channel, trace_time) VALUES",
            "<foreach collection='list' item='it' separator=','>",
            "(#{it.jobId}, #{it.originalUrl}, #{it.channel}, #{it.traceTime})",
            "</foreach>",
            "</script>"})
    int insertBatch(@Param("list") List<DataSourceTrace> list);
}
