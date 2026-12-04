package com.grsu.grsu_graduation.config;

import com.grsu.grsu_graduation.entity.User;
import com.grsu.grsu_graduation.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 只拦截需要写权限的请求；读请求和预检请求直接放行。 */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        boolean allowed = false;
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method)) {
            allowed = true;
        } else {
            String token = AuthService.bearerToken(request.getHeader("Authorization"));
            if (token != null) {
                User user = authService.validate(token);
                if (user != null) {
                    allowed = true;
                }
            }
        }

        if (!allowed) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"status\":\"UNAUTHORIZED\",\"data\":\"qt.failures.session_expired\"}");
        }
        return allowed;
    }
}
