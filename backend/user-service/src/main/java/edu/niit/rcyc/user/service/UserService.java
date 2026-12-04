package edu.niit.rcyc.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.niit.rcyc.user.common.BizException;
import edu.niit.rcyc.user.dto.CreateUserRequest;
import edu.niit.rcyc.user.dto.LoginRequest;
import edu.niit.rcyc.user.dto.LoginResponse;
import edu.niit.rcyc.user.dto.UserView;
import edu.niit.rcyc.user.entity.SysRole;
import edu.niit.rcyc.user.entity.SysUser;
import edu.niit.rcyc.user.entity.SysUserRole;
import edu.niit.rcyc.user.mapper.SysRoleMapper;
import edu.niit.rcyc.user.mapper.SysUserMapper;
import edu.niit.rcyc.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public LoginResponse login(LoginRequest request, String ip) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已停用，请联系系统管理员");
        }
        List<String> roles = roleCodesOf(user.getId());
        String token = jwtService.generate(user, roles);

        edu.niit.rcyc.user.dto.AuditRequest audit = new edu.niit.rcyc.user.dto.AuditRequest();
        audit.setUserId(user.getId());
        audit.setUsername(user.getUsername());
        audit.setAction("LOGIN");
        audit.setTarget("user:" + user.getId());
        audit.setResult("SUCCESS");
        audit.setIp(ip);
        audit.setDetail("用户登录");
        auditService.record(audit);

        return new LoginResponse(token, toView(user));
    }

    public UserView getById(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return toView(user);
    }

    public Page<UserView> pageUsers(long current, long size, String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        wrapper.orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(new Page<>(current, size), wrapper);
        Page<UserView> viewPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        viewPage.setRecords(result.getRecords().stream().map(this::toView).collect(Collectors.toList()));
        return viewPage;
    }

    @Transactional
    public UserView createUser(CreateUserRequest request) {
        String username = request.getUsername().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BizException(400, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setEmail(request.getEmail());
        user.setStatus(1);
        userMapper.insert(user);

        List<String> roleCodes = request.getRoleCodes();
        if (roleCodes == null || roleCodes.isEmpty()) {
            roleCodes = Collections.singletonList("TEACHER");
        }
        assignRoles(user.getId(), roleCodes);
        return toView(user);
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException(400, "状态只能为 0 或 1");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Transactional
    public UserView updateRoles(Long id, List<String> roleCodes) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        assignRoles(id, roleCodes == null ? Collections.emptyList() : roleCodes);
        return toView(user);
    }

    public List<String> roleCodesOf(Long userId) {
        List<SysUserRole> relations = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> roleIds = relations.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        return roleMapper.selectBatchIds(roleIds).stream()
                .map(SysRole::getRoleCode)
                .sorted()
                .collect(Collectors.toList());
    }

    private void assignRoles(Long userId, List<String> roleCodes) {
        List<String> codes = roleCodes.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        if (codes.isEmpty()) {
            return;
        }
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>().in(SysRole::getRoleCode, codes));
        if (roles.size() != codes.size()) {
            throw new BizException(400, "存在无效的角色编码");
        }
        for (SysRole role : roles) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(role.getId());
            userRoleMapper.insert(relation);
        }
    }

    private UserView toView(SysUser user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUsername(user.getUsername());
        view.setRealName(user.getRealName());
        view.setEmail(user.getEmail());
        view.setStatus(user.getStatus());
        view.setCreatedAt(user.getCreatedAt());

        List<SysUserRole> relations = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()));
        List<String> codes = new ArrayList<>();
        List<String> names = new ArrayList<>();
        if (!relations.isEmpty()) {
            List<Long> roleIds = relations.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
            for (SysRole role : roleMapper.selectBatchIds(roleIds)) {
                codes.add(role.getRoleCode());
                names.add(role.getRoleName());
            }
        }
        Collections.sort(codes);
        view.setRoles(codes);
        view.setRoleNames(names);
        return view;
    }
}
