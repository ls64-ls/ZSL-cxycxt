package edu.niit.rcyc.data.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 审计请求体（user-service POST /api/v1/internal/audit）。
 */
@Data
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
