package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdjustmentPlanView {

    private Integer planYear;

    private String cycleStart;

    private String cycleEnd;

    private String stage;

    private String dataVersion;

    private String generatedAt;

    private long sampleJobCount;

    private long sampleCompanyCount;

    private double salaryAvg;

    private int skillSampleCount;

    private int totalCount;

    private int adoptedCount;

    private List<AdjustmentItemView> items;

    private List<AdjustmentProgressStep> progress;
}
