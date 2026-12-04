package edu.niit.rcyc.curriculum.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class PointBindRequest {

    @NotNull(message = "pointIds 不能为空")
    private List<Long> pointIds;
}
