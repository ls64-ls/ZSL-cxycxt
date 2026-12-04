package edu.niit.rcyc.user.dto;

import lombok.Data;

import java.util.List;

@Data
public class UpdateRolesRequest {

    private List<String> roleCodes;
}
