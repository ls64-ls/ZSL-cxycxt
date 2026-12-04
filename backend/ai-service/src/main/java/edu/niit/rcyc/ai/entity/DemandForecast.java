package edu.niit.rcyc.ai.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

@Data
@TableName("demand_forecast")
public class DemandForecast {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String region;

    private String forecastMonth;

    private Integer demandValue;

    private String modelName;

    private LocalDateTime createdAt;
}
