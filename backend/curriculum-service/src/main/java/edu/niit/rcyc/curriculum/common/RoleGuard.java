package edu.niit.rcyc.curriculum.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 基于网关注入的 X-Roles 请求头做角色校验。
 */
public final class RoleGuard {

    public static final String SYS_ADMIN = "SYS_ADMIN";
    public static final String SEC_ADMIN = "SEC_ADMIN";
    public static final String AUDITOR = "AUDITOR";
    public static final String MAJOR_LEADER = "MAJOR_LEADER";
    public static final String TEACHER = "TEACHER";
    public static final String ANALYST = "ANALYST";

    private RoleGuard() {
    }

    public static Set<String> parseRoles(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.trim().isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> roles = new LinkedHashSet<String>();
        String[] parts = rolesHeader.split(",");
        for (String part : parts) {
            if (part != null && !part.trim().isEmpty()) {
                roles.add(part.trim().toUpperCase());
            }
        }
        return roles;
    }

    public static boolean hasAnyRole(String rolesHeader, String... allowedRoles) {
        if (allowedRoles == null || allowedRoles.length == 0) {
            return false;
        }
        Set<String> current = parseRoles(rolesHeader);
        for (String allowed : allowedRoles) {
            if (allowed != null && current.contains(allowed.trim().toUpperCase())) {
                return true;
            }
        }
        return false;
    }

    public static void requireAnyRole(String rolesHeader, String... allowedRoles) {
        if (!hasAnyRole(rolesHeader, allowedRoles)) {
            throw new BizException(403, "无操作权限，需要角色: " + Arrays.asList(allowedRoles));
        }
    }
}
