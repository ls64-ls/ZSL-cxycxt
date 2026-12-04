package edu.niit.rcyc.ai.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractionResponse {

    private List<String> skills;

    private List<String> tools;

    private List<String> abilities;

    private String modelName;
}
