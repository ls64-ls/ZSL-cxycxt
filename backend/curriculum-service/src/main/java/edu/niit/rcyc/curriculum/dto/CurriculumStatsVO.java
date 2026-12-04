package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

@Data
public class CurriculumStatsVO {

    private long courseCount;

    private long knowledgePointCount;

    private long projectCaseCount;

    private long adviceTotal;

    private long advicePending;

    private long adviceApproved;

    private long adviceRejected;
}
