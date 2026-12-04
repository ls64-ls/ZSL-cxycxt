package edu.niit.rcyc.curriculum.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdjustmentProgressStep {

    private String key;

    private String title;

    private String status;

    private String description;

    private String time;
}
