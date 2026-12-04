package edu.niit.rcyc.curriculum.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 课程维护权限：仅专业负责人或系统管理员可操作。
 */
class RoleGuardTest {

    @Test
    void major_leader_should_be_allowed() {
        assertTrue(RoleGuard.hasAnyRole("MAJOR_LEADER", RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
        assertDoesNotThrow(() -> RoleGuard.requireAnyRole("MAJOR_LEADER",
                RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
    }

    @Test
    void sys_admin_should_be_allowed() {
        assertTrue(RoleGuard.hasAnyRole("SYS_ADMIN", RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
    }

    @Test
    void teacher_should_be_rejected() {
        assertFalse(RoleGuard.hasAnyRole("TEACHER", RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
        assertThrows(BizException.class, () -> RoleGuard.requireAnyRole("TEACHER",
                RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
    }

    @Test
    void missing_roles_header_should_be_rejected() {
        assertFalse(RoleGuard.hasAnyRole(null, RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
        assertThrows(BizException.class, () -> RoleGuard.requireAnyRole(null,
                RoleGuard.MAJOR_LEADER, RoleGuard.SYS_ADMIN));
    }

    @Test
    void multi_role_header_should_be_parsed() {
        assertTrue(RoleGuard.hasAnyRole("TEACHER, MAJOR_LEADER", RoleGuard.MAJOR_LEADER));
    }
}
