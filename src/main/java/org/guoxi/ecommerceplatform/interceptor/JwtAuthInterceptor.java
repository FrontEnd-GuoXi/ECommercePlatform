package org.guoxi.ecommerceplatform.interceptor;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.guoxi.ecommerceplatform.common.AuthContext;
import org.guoxi.ecommerceplatform.util.JwtUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证拦截器 —— 把"签发了却没人校验"这步补上
 * <p>
 * 流程：从 Authorization 头抽 Bearer Token → 校验签名 + 过期 → 成功则把 userId/username 写入 ThreadLocal。
 * 失败返回 HTTP 401 语义，请求结束时清理 ThreadLocal。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String header = request.getHeader(HEADER);
        if (header == null || !header.startsWith(PREFIX)) {
            writeUnauthorized(response, "缺少 Token");
            return false;
        }

        String token = header.substring(PREFIX.length()).trim();
        if (token.isEmpty()) {
            writeUnauthorized(response, "Token 为空");
            return false;
        }

        Claims claims;
        try {
            claims = jwtUtils.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Token 校验失败 [ip={}]: {}", request.getRemoteAddr(), e.getMessage());
            writeUnauthorized(response, "Token 无效或已过期");
            return false;
        }

        // refresh token 有效期为 7 天，绝不能当 access token 访问业务接口
        if (!jwtUtils.isAccessToken(claims)) {
            writeUnauthorized(response, "Token 类型不合法");
            return false;
        }

        AuthContext.set(Long.valueOf(claims.getSubject()), claims.get("username", String.class));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    /** 统一的 401 响应，手写 JSON 避免引入额外序列化依赖 */
    private void writeUnauthorized(HttpServletResponse response, String msg) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        // 与全局 Result 结构对齐：{"code":401,"msg":"xxx","data":null}
        String body = "{\"code\":401,\"msg\":\"" + escapeJson(msg) + "\",\"data\":null}";
        response.getWriter().write(body);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
