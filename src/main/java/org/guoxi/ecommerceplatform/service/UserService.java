package org.guoxi.ecommerceplatform.service;

import org.guoxi.ecommerceplatform.dto.LoginDTO;
import org.guoxi.ecommerceplatform.dto.RegisterDTO;
import org.guoxi.ecommerceplatform.vo.LoginVO;

/**
 * 用户业务接口
 */
public interface UserService {

    /**
     * 用户注册
     *
     * @param registerDTO 注册参数（用户名、密码、手机号）
     * @return 注册成功后的登录态（token 与用户信息）
     * @throws org.guoxi.ecommerceplatform.common.BusinessException 用户名或手机号已被注册
     */
    LoginVO register(RegisterDTO registerDTO);

    /**
     * 用户登录
     *
     * @param loginDTO 登录参数（账号支持用户名或手机号）
     * @return 登录成功时返回 token 与用户信息
     * @throws org.guoxi.ecommerceplatform.common.BusinessException 账号不存在、密码错误或账号被禁用
     */
    LoginVO login(LoginDTO loginDTO);

    /**
     * 用 refresh token 换取新的 access token（旧 refresh token 同时作废轮换）
     *
     * @param refreshToken 登录时下发的 refresh token
     * @return 新的 access token / refresh token 与用户信息
     * @throws org.guoxi.ecommerceplatform.common.BusinessException refresh token 无效、已登出或账号被禁用
     */
    LoginVO refresh(String refreshToken);

    /**
     * 用户登出：删除 refresh token，使其无法再换取 access token
     *
     * @param refreshToken 登录时下发的 refresh token
     */
    void logout(String refreshToken);
}
