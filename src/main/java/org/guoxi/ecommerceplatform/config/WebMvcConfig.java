package org.guoxi.ecommerceplatform.config;

import lombok.RequiredArgsConstructor;
import org.guoxi.ecommerceplatform.interceptor.JwtAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 拦截器注册
 * <p>
 * 把 {@link JwtAuthInterceptor} 挂到所有 /api/** 路径，但放行注册入口（尚未拿 token）、
 * 登录入口（拿 token）与刷新入口（access token 过期时用 refresh token 换新）。
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/user/register", "/api/user/login", "/api/user/refresh");
    }
}
