package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {

    private long totalCount;

    private long companyCount;

    private double salaryAvg;

    private List<MonthCount> trend;

    private List<NameCount> topSkills;

    private List<RangeCount> salaryDistribution;

    private List<NameCount> regionDistribution;

    private List<NameCount> topCompanies;

    private List<NameCount> topJobs;
}
