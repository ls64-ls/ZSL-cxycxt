package edu.niit.rcyc.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
