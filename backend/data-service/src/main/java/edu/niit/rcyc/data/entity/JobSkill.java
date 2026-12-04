package edu.niit.rcyc.data.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@TableName("job_skill")
public class JobSkill {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long jobId;

    private Long skillTagId;
}
