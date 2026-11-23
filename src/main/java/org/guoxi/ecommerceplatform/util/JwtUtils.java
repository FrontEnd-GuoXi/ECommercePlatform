package org.guoxi.ecommerceplatform.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * JWT 工具类（基于 JJWT 0.12.6）
 * <p>
 * 密钥与过期时间从配置文件中读取：
 * jwt.secret（Base64 编码，解码后至少 256 位）
 * jwt.expiration（毫秒）
 */
@Component
public class JwtUtils {

    /** 用户名承载的 claim key */
    private static final String CLAIM_USERNAME = "username";

    /** Token 类型 claim key */
    private static final String CLAIM_TYPE = "type";

    /** 访问令牌类型 */
    private static final String TYPE_ACCESS = "access";

    /** 刷新令牌类型 */
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey secretKey;

    /** access token 有效期（毫秒） */
    private final long expiration;

    /** refresh token 有效期（毫秒） */
    private final long refreshExpiration;

    public JwtUtils(@Value("${jwt.secret}") String secret,
                    @Value("${jwt.expiration}") long expiration,
                    @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expiration = expiration;
        this.refreshExpiration = refreshExpiration;
    }

    /**
     * 生成 access token（短期，用于访问业务接口）
     *
     * @param userId   用户ID，写入 subject
     * @param username 用户名，写入自定义 claim
     * @return 签名后的 JWT 字符串
     */
    public String generateToken(Long userId, String username) {
        return buildToken(userId, username, TYPE_ACCESS, expiration);
    }

    /**
     * 生成 refresh token（长期，仅用于换取新的 access token，不能访问业务接口）
     */
    public String generateRefreshToken(Long userId, String username) {
        return buildToken(userId, username, TYPE_REFRESH, refreshExpiration);
    }

    private String buildToken(Long userId, String username, String type, long ttlMillis) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_USERNAME, username)
                .claim(CLAIM_TYPE, type)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlMillis))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并校验 Token（签名不合法或已过期都会抛 JwtException）
     *
     * @param token JWT 字符串
     * @return Token 中的载荷
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 校验 Token 是否有效（签名正确且未过期）
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 是否为 access token
     */
    public boolean isAccessToken(Claims claims) {
        return TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class));
    }

    /**
     * 是否为 refresh token
     */
    public boolean isRefreshToken(Claims claims) {
        return TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class));
    }

    /**
     * refresh token 有效期（毫秒），用于 Redis 中的过期时间
     */
    public long getRefreshExpiration() {
        return refreshExpiration;
    }

    /**
     * 从 Token 中取用户ID
     */
    public Long getUserId(String token) {
        return Long.valueOf(parseToken(token).getSubject());
    }

    /**
     * 从 Token 中取用户名
     */
    public String getUsername(String token) {
        return parseToken(token).get(CLAIM_USERNAME, String.class);
    }
}
