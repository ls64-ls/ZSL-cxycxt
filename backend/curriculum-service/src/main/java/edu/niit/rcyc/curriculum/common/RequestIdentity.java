package edu.niit.rcyc.curriculum.common;

import javax.servlet.http.HttpServletRequest;

/**
 * 从网关透传的请求头解析当前操作者信息。
 */
public final class RequestIdentity {

    private RequestIdentity() {
    }

    public static Long userId(HttpServletRequest request) {
        String value = request.getHeader("X-User-Id");
        if (value == null || value.trim().isEmpty()) {
            throw new BizException(400, "缺少 X-User-Id 请求头");
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            throw new BizException(400, "X-User-Id 格式非法");
        }
    }

    public static String username(HttpServletRequest request) {
        String value = request.getHeader("X-Username");
        if (value == null || value.trim().isEmpty()) {
            return "unknown";
        }
        return value.trim();
    }

    public static String roles(HttpServletRequest request) {
        return request.getHeader("X-Roles");
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            String first = forwarded.split(",")[0];
            if (first != null && !first.trim().isEmpty()) {
                return first.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
