package edu.niit.rcyc.user.common;

import org.springframework.util.StringUtils;

import java.util.Arrays;

public final class RoleGuard {

    private RoleGuard() {
    }

    public static void require(String rolesHeader, String... allowed) {
        if (!StringUtils.hasText(rolesHeader)) {
            throw new BizException(403, "缺少角色信息，拒绝访问");
        }
        boolean matched = Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(role -> Arrays.asList(allowed).contains(role));
        if (!matched) {
            throw new BizException(403, "当前角色无权限执行该操作");
        }
    }
}
