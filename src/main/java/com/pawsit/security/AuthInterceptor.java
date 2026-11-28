package com.pawsit.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawsit.common.LoginUser;
import com.pawsit.common.Result;
import com.pawsit.common.UserContext;
import com.pawsit.entity.SysUser;
import com.pawsit.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysUserMapper sysUserMapper;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(response, 401, "未登录，请先登录");
        }
        LoginUser tokenUser;
        try {
            tokenUser = jwtUtil.parse(header.substring(7));
        } catch (Exception e) {
            return reject(response, 401, "登录凭证无效或已过期");
        }
        SysUser user = sysUserMapper.selectById(tokenUser.id());
        if (user == null) {
            return reject(response, 401, "用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            return reject(response, 403, "账号已被禁用，请联系管理员");
        }
        LoginUser loginUser = new LoginUser(user.getId(),
                com.pawsit.common.enums.UserRole.from(user.getRole()), user.getNickname());
        UserContext.set(loginUser);

        if (handler instanceof HandlerMethod handlerMethod) {
            RequireRole required = handlerMethod.getMethodAnnotation(RequireRole.class);
            if (required == null) {
                required = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
            }
            if (required != null && required.value() != loginUser.role()) {
                return reject(response, 403, "当前角色无权访问该接口");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean reject(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(status, message)));
        return false;
    }
}
