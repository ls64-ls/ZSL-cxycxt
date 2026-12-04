package edu.niit.rcyc.data.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.niit.rcyc.data.common.ApiResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 内部接口令牌校验：X-Internal-Token 必须等于 rcyc.internal.token，否则 403。
 */
@Component
public class InternalTokenInterceptor implements HandlerInterceptor {

    private final RcycProperties properties;

    private final ObjectMapper objectMapper;

    public InternalTokenInterceptor(RcycProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String token = request.getHeader("X-Internal-Token");
        if (properties.getInternal().getToken() != null
                && properties.getInternal().getToken().equals(token)) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(403, "无效的内部调用令牌")));
        return false;
    }
}
