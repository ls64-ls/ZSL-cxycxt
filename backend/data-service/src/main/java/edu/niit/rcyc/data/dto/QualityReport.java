package edu.niit.rcyc.data.dto;

import edu.niit.rcyc.data.entity.DataQualityIssue;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QualityReport {

    private ImportTaskDetail task;

    private List<IssueTypeCount> issueCounts;

    private List<DataQualityIssue> recentIssues;
}
