package edu.niit.rcyc.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final Key signingKey;

    public JwtAuthFilter(@Value("${security.jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }
        if (path.contains("/internal/")) {
            return writeError(exchange, HttpStatus.FORBIDDEN, 403, "内部接口不允许外部访问");
        }
        if (isWhitelisted(path)) {
            return chain.filter(exchange);
        }

        String header = request.getHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, 401, "未登录或登录已过期");
        }

        Claims claims;
        try {
            claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(header.substring(7))
                    .getBody();
        } catch (Exception ex) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, 401, "登录凭证无效或已过期");
        }

        Object rawRoles = claims.get("roles");
        List<String> roles = rawRoles instanceof List ? (List<String>) rawRoles : Collections.emptyList();

        if (!authorized(path, request.getMethod(), roles)) {
            return writeError(exchange, HttpStatus.FORBIDDEN, 403, "当前角色无权限执行该操作");
        }

        ServerHttpRequest mutated = request.mutate()
                .headers(headers -> {
                    headers.remove("X-User-Id");
                    headers.remove("X-Username");
                    headers.remove("X-Roles");
                })
                .header("X-User-Id", String.valueOf(claims.get("userId")))
                .header("X-Username", String.valueOf(claims.getSubject()))
                .header("X-Roles", String.join(",", roles))
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean isWhitelisted(String path) {
        return path.equals("/api/v1/auth/login")
                || path.startsWith("/actuator/health")
                || path.startsWith("/actuator/info");
    }

    private boolean authorized(String path, HttpMethod method, List<String> roles) {
        if (path.startsWith("/api/v1/users")) {
            return hasAny(roles, "SYS_ADMIN");
        }
        if (path.startsWith("/api/v1/audit")) {
            return hasAny(roles, "SYS_ADMIN", "AUDITOR", "SEC_ADMIN");
        }
        if (path.startsWith("/api/v1/data/import")
                || path.startsWith("/api/v1/data/quality")
                || path.startsWith("/api/v1/data/collection-tasks")
                || path.startsWith("/api/v1/data/jobs/reindex")) {
            return hasAny(roles, "ANALYST", "SYS_ADMIN");
        }
        if (path.startsWith("/api/v1/data/reports")) {
            return hasAny(roles, "ANALYST", "SYS_ADMIN", "MAJOR_LEADER");
        }
        if (path.startsWith("/api/v1/curriculum")) {
            if (HttpMethod.GET.equals(method)) {
                return true;
            }
            if (path.endsWith("/approve")) {
                return hasAny(roles, "MAJOR_LEADER", "SYS_ADMIN");
            }
            if (HttpMethod.POST.equals(method) && path.contains("/advice")) {
                return hasAny(roles, "TEACHER", "MAJOR_LEADER", "SYS_ADMIN");
            }
            return hasAny(roles, "MAJOR_LEADER", "SYS_ADMIN");
        }
        if (path.equals("/api/v1/ai/extract") && HttpMethod.POST.equals(method)) {
            return hasAny(roles, "TEACHER", "ANALYST", "MAJOR_LEADER", "SYS_ADMIN");
        }
        return true;
    }

    private boolean hasAny(List<String> roles, String... expected) {
        return Arrays.stream(expected).anyMatch(roles::contains);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, int code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
