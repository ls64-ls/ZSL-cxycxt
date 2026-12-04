package edu.niit.rcyc.data.dto;

import lombok.Data;

/**
 * 语义检索请求。
 */
@Data
public class SemanticSearchRequest {

    private String query;

    private String region;

    private Integer size = 10;
}
