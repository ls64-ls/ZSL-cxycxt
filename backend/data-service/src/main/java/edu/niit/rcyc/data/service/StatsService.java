package edu.niit.rcyc.data.service;

import edu.niit.rcyc.data.dto.DashboardInsight;
import edu.niit.rcyc.data.dto.DashboardStats;
import edu.niit.rcyc.data.dto.MonthCount;
import edu.niit.rcyc.data.dto.NameCount;
import edu.niit.rcyc.data.dto.RangeCount;
import edu.niit.rcyc.data.dto.SkillHeat;
import edu.niit.rcyc.data.mapper.StatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final String[] SALARY_BUCKETS = {"<8K", "8-12K", "12-20K", "20-30K", "30K+"};

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final StatsMapper statsMapper;

    @Cacheable(cacheNames = "dashboard", key = "#region + ':' + #start + ':' + #end")
    public DashboardStats dashboard(String region, LocalDate start, LocalDate end) {
        LocalDateTime startTime = start == null ? null : start.atStartOfDay();
        LocalDateTime endTime = end == null ? null : end.atTime(23, 59, 59);
        long totalCount = statsMapper.countJobs(region, startTime, endTime);
        long companyCount = statsMapper.countCompanies(region, startTime, endTime);
        Double average = statsMapper.avgSalary(region, startTime, endTime);
        double salaryAvg = average == null ? 0D : round2(average * 1000D);
        return new DashboardStats(
                totalCount,
                companyCount,
                salaryAvg,
                statsMapper.monthlyTrend(region, startTime, endTime),
                statsMapper.topSkills(region, startTime, endTime, 10),
                fillSalaryBuckets(statsMapper.salaryDistribution(region, startTime, endTime)),
                statsMapper.regionDistribution(region, startTime, endTime),
                statsMapper.topCompanies(region, startTime, endTime, 10),
                statsMapper.topJobs(region, startTime, endTime, 10));
    }

    @Cacheable(cacheNames = "dashboardInsight", key = "#region + ':' + #start + ':' + #end")
    public DashboardInsight insights(String region, LocalDate start, LocalDate end) {
        LocalDateTime startTime = start == null ? null : start.atStartOfDay();
        LocalDateTime endTime = end == null ? null : end.atTime(23, 59, 59);
        long totalCount = statsMapper.countJobs(region, startTime, endTime);
        long aiJobCount = statsMapper.countAiJobs(region, startTime, endTime);
        double aiJobRatio = totalCount == 0 ? 0D : round2(aiJobCount * 100D / totalCount);

        List<DashboardInsight.Segment> structure = new ArrayList<DashboardInsight.Segment>();
        for (NameCount item : statsMapper.aiStructure(region, startTime, endTime)) {
            double ratio = aiJobCount == 0 ? 0D : round2(item.getCount() * 100D / aiJobCount);
            structure.add(new DashboardInsight.Segment(item.getName(), item.getCount(), ratio));
        }

        LocalDateTime recentFrom = LocalDateTime.now().minusDays(90);
        LocalDateTime previousFrom = recentFrom.minusDays(90);
        List<DashboardInsight.SkillGrowth> emerging =
                statsMapper.emergingSkills(region, recentFrom, previousFrom, 30);
        List<DashboardInsight.SkillGrowth> signals = new ArrayList<DashboardInsight.SkillGrowth>();
        for (DashboardInsight.SkillGrowth item : emerging) {
            if (item.getPreviousCount() > 0) {
                double growth = (item.getRecentCount() - item.getPreviousCount()) * 100D
                        / item.getPreviousCount();
                item.setGrowthRate(round2(growth));
            }
            if (item.getGrowthRate() == null || item.getGrowthRate() > 0) {
                signals.add(item);
            }
        }
        signals.sort((left, right) -> {
            if (left.getGrowthRate() == null && right.getGrowthRate() == null) {
                return Long.compare(right.getRecentCount(), left.getRecentCount());
            }
            if (left.getGrowthRate() == null) {
                return -1;
            }
            if (right.getGrowthRate() == null) {
                return 1;
            }
            return Double.compare(right.getGrowthRate(), left.getGrowthRate());
        });
        if (signals.size() > 6) {
            signals = new ArrayList<DashboardInsight.SkillGrowth>(signals.subList(0, 6));
        }

        List<DashboardInsight.TopJobDetail> topJobs =
                statsMapper.topJobDetails(region, startTime, endTime, 8);
        for (DashboardInsight.TopJobDetail item : topJobs) {
            double share = totalCount == 0 ? 0D : round2(item.getCount() * 100D / totalCount);
            item.setShare(share);
            item.setLevel(share >= 3D ? "高需求" : share >= 1.5D ? "稳定" : "关注");
            item.setCoreSkills(firstTags(item.getCoreSkills(), 3));
        }

        return new DashboardInsight(aiJobCount, aiJobRatio, structure, signals, topJobs,
                statsMapper.latestUpdatedAt());
    }

    public String latestUpdatedAt() {
        return statsMapper.latestUpdatedAt();
    }

    @Cacheable(cacheNames = "skillHeat", key = "#limit")
    public List<SkillHeat> skillHeat(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return statsMapper.skillHeat(safeLimit);
    }

    @Cacheable(cacheNames = "monthlyStats", key = "#region + ':' + #months")
    public List<MonthCount> monthlyStats(String region, int months) {
        int safeMonths = Math.max(1, Math.min(months, 36));
        LocalDate firstMonth = LocalDate.now().withDayOfMonth(1).minusMonths(safeMonths - 1L);
        Map<String, Long> counts = new HashMap<String, Long>();
        for (MonthCount item : statsMapper.monthlyStats(region, firstMonth.atStartOfDay())) {
            counts.put(item.getMonth(), item.getCount());
        }
        List<MonthCount> result = new ArrayList<MonthCount>(safeMonths);
        for (int i = 0; i < safeMonths; i++) {
            String month = firstMonth.plusMonths(i).format(MONTH_FORMAT);
            Long count = counts.get(month);
            result.add(new MonthCount(month, count == null ? 0L : count));
        }
        return result;
    }

    private List<RangeCount> fillSalaryBuckets(List<RangeCount> buckets) {
        Map<String, Long> counts = new HashMap<String, Long>();
        for (RangeCount bucket : buckets) {
            counts.put(bucket.getRange(), bucket.getCount());
        }
        List<RangeCount> result = new ArrayList<RangeCount>(SALARY_BUCKETS.length);
        for (String bucket : SALARY_BUCKETS) {
            Long count = counts.get(bucket);
            result.add(new RangeCount(bucket, count == null ? 0L : count));
        }
        return result;
    }

    private String firstTags(String tags, int limit) {
        if (tags == null || tags.trim().isEmpty()) {
            return "";
        }
        String[] parts = tags.split("/");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parts.length && i < limit; i++) {
            String tag = parts[i].trim();
            if (tag.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" / ");
            }
            builder.append(tag);
        }
        return builder.toString();
    }

    private double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }
}
