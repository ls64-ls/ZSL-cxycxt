package edu.niit.rcyc.ai.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JobDetailDto {

    private Long id;

    private String jobTitle;

    private String companyName;

    private String region;

    private String description;

    private String skillsRequired;
}
