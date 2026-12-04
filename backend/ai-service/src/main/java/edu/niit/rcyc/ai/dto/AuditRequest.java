package edu.niit.rcyc.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditRequest {

    private Long userId;

    private String username;

    private String action;

    private String target;

    private String result;

    private String ip;

    private String detail;
}
