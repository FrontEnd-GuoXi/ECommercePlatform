package org.guoxi.ecommerceplatform.common;

/**
 * 登录用户上下文（ThreadLocal）
 * <p>
 * JWT 拦截器解析成功后，把 userId / username 写入；
 * Controller / Service 层随时可取；请求结束由拦截器清理，防止内存泄漏。
 */
public final class AuthContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();

    private AuthContext() {}

    /** 拦截器解析成功后写入 */
    public static void set(Long userId, String username) {
        USER_ID.set(userId);
        USERNAME.set(username);
    }

    /** 获取当前登录用户 ID */
    public static Long getUserId() {
        return USER_ID.get();
    }

    /** 获取当前登录用户名 */
    public static String getUsername() {
        return USERNAME.get();
    }

    /** 请求结束后必须调用，防止 Tomcat 线程池复用导致数据串台 */
    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
    }
}
