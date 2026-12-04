package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.DataQualityIssue;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DataQualityIssueMapper extends BaseMapper<DataQualityIssue> {

    @Insert({"<script>",
            "INSERT INTO data_quality_issue (job_id, task_id, issue_type, detail) VALUES",
            "<foreach collection='list' item='it' separator=','>",
            "(#{it.jobId}, #{it.taskId}, #{it.issueType}, #{it.detail})",
            "</foreach>",
            "</script>"})
    int insertBatch(@Param("list") List<DataQualityIssue> list);
}
