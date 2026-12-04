package edu.niit.rcyc.user.service;

import edu.niit.rcyc.user.entity.SysUser;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "rcyc-industry-talent-forecast-jwt-secret-2024-test-only", 8);

    @Test
    void AC_BIZ_02_tokenCarriesUserIdAndRoles() {
        SysUser user = new SysUser();
        user.setId(9L);
        user.setUsername("leader");
        List<String> roles = Arrays.asList("MAJOR_LEADER", "TEACHER");

        String token = jwtService.generate(user, roles);
        Claims claims = jwtService.parse(token);

        assertEquals("leader", claims.getSubject());
        assertEquals(9, ((Number) claims.get("userId")).intValue());
        assertTrue(((List<?>) claims.get("roles")).contains("MAJOR_LEADER"));
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }
}
