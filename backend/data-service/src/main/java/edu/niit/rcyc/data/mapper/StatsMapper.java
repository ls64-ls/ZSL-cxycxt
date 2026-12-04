package edu.niit.rcyc.data.mapper;

import edu.niit.rcyc.data.dto.DashboardInsight;
import edu.niit.rcyc.data.dto.IssueTypeCount;
import edu.niit.rcyc.data.dto.MonthCount;
import edu.niit.rcyc.data.dto.NameCount;
import edu.niit.rcyc.data.dto.RangeCount;
import edu.niit.rcyc.data.dto.SkillHeat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StatsMapper {

    @Select({"<script>",
            "SELECT COUNT(*) FROM job_sample WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "</script>"})
    long countJobs(@Param("region") String region,
                   @Param("start") LocalDateTime start,
                   @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT COUNT(DISTINCT company_name) FROM job_sample WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "</script>"})
    long countCompanies(@Param("region") String region,
                        @Param("start") LocalDateTime start,
                        @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT AVG((COALESCE(salary_min, 0) + COALESCE(salary_max, 0)) / 2) FROM job_sample",
            "WHERE deleted = 0 AND salary_min IS NOT NULL AND salary_max IS NOT NULL",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "</script>"})
    Double avgSalary(@Param("region") String region,
                     @Param("start") LocalDateTime start,
                     @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT DATE_FORMAT(collected_at, '%Y-%m') AS month, COUNT(*) AS count FROM job_sample",
            "WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "GROUP BY DATE_FORMAT(collected_at, '%Y-%m') ORDER BY month",
            "</script>"})
    List<MonthCount> monthlyTrend(@Param("region") String region,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT region AS name, COUNT(*) AS count FROM job_sample WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "GROUP BY region ORDER BY count DESC",
            "</script>"})
    List<NameCount> regionDistribution(@Param("region") String region,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT CASE",
            " WHEN t.mid &lt; 8 THEN '&lt;8K'",
            " WHEN t.mid &lt; 12 THEN '8-12K'",
            " WHEN t.mid &lt; 20 THEN '12-20K'",
            " WHEN t.mid &lt; 30 THEN '20-30K'",
            " ELSE '30K+' END AS `range`, COUNT(*) AS count",
            "FROM (SELECT (COALESCE(salary_min, 0) + COALESCE(salary_max, 0)) / 2 AS mid FROM job_sample",
            " WHERE deleted = 0 AND salary_min IS NOT NULL AND salary_max IS NOT NULL",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            ") t GROUP BY `range`",
            "</script>"})
    List<RangeCount> salaryDistribution(@Param("region") String region,
                                        @Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT st.tag_name AS name, COUNT(*) AS count FROM job_skill js",
            "JOIN skill_tag st ON st.id = js.skill_tag_id",
            "JOIN job_sample j ON j.id = js.job_id",
            "WHERE j.deleted = 0",
            "<if test='region != null and region != \"\"'> AND j.region = #{region}</if>",
            "<if test='start != null'> AND j.collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND j.collected_at &lt;= #{end}</if>",
            "GROUP BY st.tag_name ORDER BY count DESC LIMIT #{limit}",
            "</script>"})
    List<NameCount> topSkills(@Param("region") String region,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("limit") int limit);

    @Select({"<script>",
            "SELECT company_name AS name, COUNT(*) AS count FROM job_sample WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "GROUP BY company_name ORDER BY count DESC LIMIT #{limit}",
            "</script>"})
    List<NameCount> topCompanies(@Param("region") String region,
                                 @Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end,
                                 @Param("limit") int limit);

    @Select({"<script>",
            "SELECT job_title AS name, COUNT(*) AS count FROM job_sample WHERE deleted = 0",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "GROUP BY job_title ORDER BY count DESC LIMIT #{limit}",
            "</script>"})
    List<NameCount> topJobs(@Param("region") String region,
                            @Param("start") LocalDateTime start,
                            @Param("end") LocalDateTime end,
                            @Param("limit") int limit);

    @Select("SELECT st.tag_name AS name, COUNT(*) AS value FROM job_skill js " +
            "JOIN skill_tag st ON st.id = js.skill_tag_id " +
            "JOIN job_sample j ON j.id = js.job_id " +
            "WHERE j.deleted = 0 GROUP BY st.tag_name ORDER BY value DESC LIMIT #{limit}")
    List<SkillHeat> skillHeat(@Param("limit") int limit);

    @Select({"<script>",
            "SELECT DATE_FORMAT(collected_at, '%Y-%m') AS month, COUNT(*) AS count FROM job_sample",
            "WHERE deleted = 0 AND collected_at &gt;= #{from}",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "GROUP BY DATE_FORMAT(collected_at, '%Y-%m') ORDER BY month",
            "</script>"})
    List<MonthCount> monthlyStats(@Param("region") String region, @Param("from") LocalDateTime from);

    @Select("SELECT issue_type AS issueType, COUNT(*) AS count FROM data_quality_issue " +
            "WHERE task_id = #{taskId} GROUP BY issue_type")
    List<IssueTypeCount> issueTypeCounts(@Param("taskId") String taskId);

    @Select({"<script>",
            "SELECT COUNT(*) FROM job_sample WHERE deleted = 0",
            "AND (job_title LIKE '%AI%' OR job_title LIKE '%人工智能%' OR job_title LIKE '%大模型%'",
            " OR job_title LIKE '%算法%' OR job_title LIKE '%智能%')",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "</script>"})
    long countAiJobs(@Param("region") String region,
                     @Param("start") LocalDateTime start,
                     @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT CASE",
            " WHEN job_title LIKE '%算法%' OR job_title LIKE '%模型%' THEN '算法与模型'",
            " WHEN job_title LIKE '%数据%' THEN '数据与标注'",
            " WHEN job_title LIKE '%测试%' THEN '测试与运维'",
            " ELSE 'AI 应用开发' END AS name, COUNT(*) AS count",
            "FROM job_sample WHERE deleted = 0",
            "AND (job_title LIKE '%AI%' OR job_title LIKE '%人工智能%' OR job_title LIKE '%大模型%'",
            " OR job_title LIKE '%算法%' OR job_title LIKE '%智能%')",
            "<if test='region != null and region != \"\"'> AND region = #{region}</if>",
            "<if test='start != null'> AND collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND collected_at &lt;= #{end}</if>",
            "GROUP BY name ORDER BY count DESC",
            "</script>"})
    List<NameCount> aiStructure(@Param("region") String region,
                                @Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT st.tag_name AS name,",
            " SUM(CASE WHEN j.collected_at &gt;= #{recentFrom} THEN 1 ELSE 0 END) AS recentCount,",
            " SUM(CASE WHEN j.collected_at &gt;= #{previousFrom} AND j.collected_at &lt; #{recentFrom}",
            " THEN 1 ELSE 0 END) AS previousCount",
            "FROM job_skill js",
            "JOIN skill_tag st ON st.id = js.skill_tag_id",
            "JOIN job_sample j ON j.id = js.job_id",
            "WHERE j.deleted = 0",
            "<if test='region != null and region != \"\"'> AND j.region = #{region}</if>",
            "GROUP BY st.tag_name HAVING recentCount &gt; 0",
            "ORDER BY recentCount DESC LIMIT #{limit}",
            "</script>"})
    List<DashboardInsight.SkillGrowth> emergingSkills(@Param("region") String region,
                                                      @Param("recentFrom") LocalDateTime recentFrom,
                                                      @Param("previousFrom") LocalDateTime previousFrom,
                                                      @Param("limit") int limit);

    @Select({"<script>",
            "SELECT j.job_title AS name, COUNT(DISTINCT j.id) AS count,",
            " GROUP_CONCAT(DISTINCT st.tag_name ORDER BY st.tag_name SEPARATOR '/') AS coreSkills",
            "FROM job_sample j",
            "LEFT JOIN job_skill js ON js.job_id = j.id",
            "LEFT JOIN skill_tag st ON st.id = js.skill_tag_id",
            "WHERE j.deleted = 0",
            "<if test='region != null and region != \"\"'> AND j.region = #{region}</if>",
            "<if test='start != null'> AND j.collected_at &gt;= #{start}</if>",
            "<if test='end != null'> AND j.collected_at &lt;= #{end}</if>",
            "GROUP BY j.job_title ORDER BY count DESC LIMIT #{limit}",
            "</script>"})
    List<DashboardInsight.TopJobDetail> topJobDetails(@Param("region") String region,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end,
                                                      @Param("limit") int limit);

    @Select("SELECT DATE_FORMAT(MAX(updated_at), '%Y-%m-%d %H:%i') FROM job_sample WHERE deleted = 0")
    String latestUpdatedAt();
}
