package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.JobSample;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface JobSampleMapper extends BaseMapper<JobSample> {

    /**
     * 按唯一键 uk_job_identity(company_name, job_title, collected_at) 批量覆盖写入（AC-DATA-03）。
     */
    @Insert({"<script>",
            "INSERT INTO job_sample (job_title, company_name, company_id, industry, company_scale, company_address,",
            " region, city, salary_min, salary_max, education, experience, headcount, job_status, description,",
            " skills_required, source_url, source_channel, collected_at, import_task_id, quality_score, data_status)",
            "VALUES",
            "<foreach collection='list' item='it' separator=','>",
            "(#{it.jobTitle}, #{it.companyName}, #{it.companyId}, #{it.industry}, #{it.companyScale}, #{it.companyAddress},",
            " #{it.region}, #{it.city}, #{it.salaryMin}, #{it.salaryMax}, #{it.education}, #{it.experience}, #{it.headcount},",
            " #{it.jobStatus}, #{it.description}, #{it.skillsRequired}, #{it.sourceUrl}, #{it.sourceChannel}, #{it.collectedAt},",
            " #{it.importTaskId}, #{it.qualityScore}, #{it.dataStatus})",
            "</foreach>",
            "ON DUPLICATE KEY UPDATE",
            " company_id = VALUES(company_id),",
            " industry = COALESCE(VALUES(industry), industry),",
            " company_scale = COALESCE(VALUES(company_scale), company_scale),",
            " company_address = COALESCE(VALUES(company_address), company_address),",
            " region = VALUES(region),",
            " city = VALUES(city),",
            " salary_min = VALUES(salary_min),",
            " salary_max = VALUES(salary_max),",
            " education = VALUES(education),",
            " experience = VALUES(experience),",
            " headcount = VALUES(headcount),",
            " job_status = VALUES(job_status),",
            " description = VALUES(description),",
            " skills_required = VALUES(skills_required),",
            " source_url = VALUES(source_url),",
            " source_channel = VALUES(source_channel),",
            " import_task_id = VALUES(import_task_id),",
            " quality_score = VALUES(quality_score),",
            " data_status = VALUES(data_status),",
            " deleted = 0,",
            " updated_at = NOW()",
            "</script>"})
    int batchUpsert(@Param("list") List<JobSample> list);

    /**
     * 查询已存在的唯一键（company_name + job_title + collected_at）用于 DUPLICATE 检测。
     */
    @Select({"<script>",
            "SELECT company_name AS companyName, job_title AS jobTitle, collected_at AS collectedAt",
            "FROM job_sample WHERE deleted = 0 AND company_name IN",
            "<foreach collection='names' item='name' open='(' separator=',' close=')'>#{name}</foreach>",
            "AND collected_at IN",
            "<foreach collection='times' item='time' open='(' separator=',' close=')'>#{time}</foreach>",
            "</script>"})
    List<JobSample> selectIdentities(@Param("times") List<LocalDateTime> times,
                                     @Param("names") List<String> names);

    /**
     * 导入完成后按 import_task_id 回查主键。
     */
    @Select("SELECT id, company_name AS companyName, job_title AS jobTitle, collected_at AS collectedAt " +
            "FROM job_sample WHERE import_task_id = #{taskId} AND deleted = 0")
    List<JobSample> selectByImportTaskId(@Param("taskId") String taskId);
}
