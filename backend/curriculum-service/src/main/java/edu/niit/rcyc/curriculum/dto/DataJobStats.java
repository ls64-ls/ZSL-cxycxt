package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import java.util.List;

@Data
public class DataJobStats {

    private long totalCount;

    private long companyCount;

    private double salaryAvg;

    private List<DataNameCount> topJobs;
}
