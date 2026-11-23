package org.guoxi.ecommerceplatform.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Refresh Token 存储（Redis）
 * <p>
 * refresh token 是有状态凭证：签发时写入 Redis 并设置与 token 一致的过期时间，
 * 登出时删除即可立即失效；刷新时先校验存在性，再删除旧 token 完成轮换。
 */
@Component
@RequiredArgsConstructor
public class RefreshTokenStore {

    private static final String KEY_PREFIX = "auth:refresh:";

    private final StringRedisTemplate redisTemplate;

    /**
     * 保存 refresh token
     *
     * @param refreshToken refresh token 原文
     * @param userId       所属用户ID
     * @param ttlMillis    与 token 有效期一致的过期时间（毫秒）
     */
    public void save(String refreshToken, Long userId, long ttlMillis) {
        redisTemplate.opsForValue()
                .set(key(refreshToken), String.valueOf(userId), Duration.ofMillis(ttlMillis));
    }

    /**
     * token 是否仍然有效（未被登出、未被轮换）
     */
    public boolean exists(String refreshToken) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(refreshToken)));
    }

    /**
     * 删除 token：登出或轮换时调用
     */
    public void remove(String refreshToken) {
        redisTemplate.delete(key(refreshToken));
    }

    private String key(String refreshToken) {
        return KEY_PREFIX + refreshToken;
    }
}
