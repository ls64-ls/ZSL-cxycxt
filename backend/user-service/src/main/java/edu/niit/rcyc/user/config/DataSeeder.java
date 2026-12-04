package edu.niit.rcyc.user.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.niit.rcyc.user.entity.SysRole;
import edu.niit.rcyc.user.entity.SysUser;
import edu.niit.rcyc.user.entity.SysUserRole;
import edu.niit.rcyc.user.mapper.SysRoleMapper;
import edu.niit.rcyc.user.mapper.SysUserMapper;
import edu.niit.rcyc.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String DEFAULT_PASSWORD = "Admin@123";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, String> roles = new LinkedHashMap<>();
        roles.put("SYS_ADMIN", "系统管理员");
        roles.put("SEC_ADMIN", "安全管理员");
        roles.put("AUDITOR", "审计员");
        roles.put("MAJOR_LEADER", "专业负责人");
        roles.put("TEACHER", "教师");
        roles.put("ANALYST", "数据分析员");
        roles.forEach(this::ensureRole);

        ensureUser("admin", "系统管理员", "admin@niit.edu.cn", "SYS_ADMIN");
        ensureUser("security", "安全管理员", "security@niit.edu.cn", "SEC_ADMIN");
        ensureUser("auditor", "审计员", "auditor@niit.edu.cn", "AUDITOR");
        ensureUser("leader", "专业负责人", "leader@niit.edu.cn", "MAJOR_LEADER");
        ensureUser("teacher", "教师", "teacher@niit.edu.cn", "TEACHER");
        ensureUser("analyst", "数据分析员", "analyst@niit.edu.cn", "ANALYST");
    }

    private void ensureRole(String code, String name) {
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, code));
        if (role == null) {
            role = new SysRole();
            role.setRoleCode(code);
            role.setRoleName(name);
            role.setDescription(name);
            roleMapper.insert(role);
            log.info("初始化角色 {}", code);
        }
    }

    private void ensureUser(String username, String realName, String email, String roleCode) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            user = new SysUser();
            user.setUsername(username);
            user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
            user.setRealName(realName);
            user.setEmail(email);
            user.setStatus(1);
            userMapper.insert(user);
            log.info("初始化演示账号 {}", username);
        }
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode));
        if (role == null) {
            throw new IllegalStateException("角色不存在：" + roleCode);
        }
        Long count = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, user.getId())
                .eq(SysUserRole::getRoleId, role.getId()));
        if (count == null || count == 0) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(user.getId());
            relation.setRoleId(role.getId());
            userRoleMapper.insert(relation);
        }
    }
}
