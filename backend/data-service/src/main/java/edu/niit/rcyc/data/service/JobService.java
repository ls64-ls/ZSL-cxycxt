package edu.niit.rcyc.data.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.ExtractionProgress;
import edu.niit.rcyc.data.dto.JobDetailVO;
import edu.niit.rcyc.data.dto.JobInternalVO;
import edu.niit.rcyc.data.dto.SearchResult;
import edu.niit.rcyc.data.entity.DataSourceTrace;
import edu.niit.rcyc.data.entity.JobSample;
import edu.niit.rcyc.data.mapper.DataSourceTraceMapper;
import edu.niit.rcyc.data.mapper.JobSampleMapper;
import edu.niit.rcyc.data.mapper.JobSkillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobSampleMapper jobSampleMapper;

    private final DataSourceTraceMapper traceMapper;

    private final JobSkillMapper jobSkillMapper;

    private final JobSearchService jobSearchService;

    public Page<JobSample> page(long page, long size, String region, String city, String skill, String keyword,
                                LocalDate start, LocalDate end, Integer minSalary, Integer maxSalary) {
        LambdaQueryWrapper<JobSample> wrapper = Wrappers.lambdaQuery(JobSample.class);
        wrapper.eq(isNotBlank(region), JobSample::getRegion, region)
                .eq(isNotBlank(city), JobSample::getCity, city)
                .ge(start != null, JobSample::getCollectedAt, start == null ? null : start.atStartOfDay())
                .le(end != null, JobSample::getCollectedAt, end == null ? null : end.atTime(23, 59, 59))
                .ge(minSalary != null, JobSample::getSalaryMax, minSalary)
                .le(maxSalary != null, JobSample::getSalaryMin, maxSalary)
                .and(isNotBlank(keyword), query -> query
                        .like(JobSample::getJobTitle, keyword)
                        .or().like(JobSample::getCompanyName, keyword)
                        .or().like(JobSample::getDescription, keyword))
                .apply(isNotBlank(skill), "id IN (SELECT js.job_id FROM job_skill js "
                        + "JOIN skill_tag st ON st.id = js.skill_tag_id WHERE st.tag_name = {0})", skill)
                .orderByDesc(JobSample::getCollectedAt)
                .orderByDesc(JobSample::getId);
        return jobSampleMapper.selectPage(new Page<JobSample>(page, size), wrapper);
    }

    /**
     * 抽取进度：data_status=2 表示已完成 AI 抽取，其余视为待处理（AC-AI-01 异步进度反馈）。
     */
    public ExtractionProgress extractionProgress() {
        long total = jobSampleMapper.selectCount(null);
        long done = jobSampleMapper.selectCount(Wrappers.<JobSample>lambdaQuery()
                .eq(JobSample::getDataStatus, 2));
        long pending = total - done;
        double percent = total == 0L ? 100D : Math.round(done * 1000D / total) / 10D;
        return new ExtractionProgress(total, done, pending, percent);
    }

    @Cacheable(cacheNames = "jobDetail", key = "#id")
    public JobDetailVO detail(Long id) {
        JobSample job = requireJob(id);
        return new JobDetailVO(job, traces(id), jobSkillMapper.selectSkillNames(id));
    }

    public List<DataSourceTrace> traces(Long jobId) {
        return traceMapper.selectList(Wrappers.<DataSourceTrace>lambdaQuery()
                .eq(DataSourceTrace::getJobId, jobId)
                .orderByAsc(DataSourceTrace::getId));
    }

    public SearchResult search(String keyword, String region, long page, long size) {
        return jobSearchService.search(keyword, region, (int) page, (int) size);
    }

    public SearchResult semanticSearch(String query, String region, int size) {
        return jobSearchService.semanticSearch(query, region, size);
    }

    public SearchResult similarJobs(Long id, int size) {
        return jobSearchService.similarJobs(id, size);
    }

    @CacheEvict(cacheNames = {"dashboard", "skillHeat", "monthlyStats", "jobDetail"}, allEntries = true)
    public int reindex() {
        return jobSearchService.reindexAll();
    }

    public JobInternalVO internal(Long id) {
        JobSample job = requireJob(id);
        JobInternalVO vo = new JobInternalVO();
        vo.setId(job.getId());
        vo.setJobTitle(job.getJobTitle());
        vo.setCompanyName(job.getCompanyName());
        vo.setRegion(job.getRegion());
        vo.setDescription(job.getDescription());
        vo.setSkillsRequired(job.getSkillsRequired());
        vo.setEducation(job.getEducation());
        vo.setExperience(job.getExperience());
        return vo;
    }

    @CacheEvict(cacheNames = "jobDetail", key = "#id")
    public void markExtracted(Long id) {
        requireJob(id);
        JobSample update = new JobSample();
        update.setId(id);
        update.setDataStatus(2);
        if (jobSampleMapper.updateById(update) == 0) {
            throw new BizException(404, "岗位不存在: " + id);
        }
    }

    private JobSample requireJob(Long id) {
        JobSample job = jobSampleMapper.selectById(id);
        if (job == null) {
            throw new BizException(404, "岗位不存在: " + id);
        }
        return job;
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
