package edu.niit.rcyc.user.controller;

import edu.niit.rcyc.user.common.ApiResponse;
import edu.niit.rcyc.user.common.BizException;
import edu.niit.rcyc.user.dto.LoginRequest;
import edu.niit.rcyc.user.dto.LoginResponse;
import edu.niit.rcyc.user.dto.UserView;
import edu.niit.rcyc.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletRequest httpRequest) {
        String forwarded = httpRequest.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isEmpty()
                ? forwarded.split(",")[0].trim()
                : httpRequest.getRemoteAddr();
        return ApiResponse.ok(userService.login(request, ip));
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me(@RequestHeader(value = "X-User-Id", required = false) Long userId) {
        if (userId == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return ApiResponse.ok(userService.getById(userId));
    }
}
