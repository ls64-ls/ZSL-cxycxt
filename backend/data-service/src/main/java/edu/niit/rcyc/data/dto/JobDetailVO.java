package edu.niit.rcyc.data.dto;

import edu.niit.rcyc.data.entity.DataSourceTrace;
import edu.niit.rcyc.data.entity.JobSample;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobDetailVO {

    private JobSample job;

    private List<DataSourceTrace> traces;

    private List<String> skills;
}
