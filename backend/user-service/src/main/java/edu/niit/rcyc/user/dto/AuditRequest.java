package edu.niit.rcyc.user.dto;

import lombok.Data;

@Data
public class AuditRequest {

    private Long userId;
    private String username;
    private String action;
    private String target;
    private String result;
    private String ip;
    private String detail;
}
