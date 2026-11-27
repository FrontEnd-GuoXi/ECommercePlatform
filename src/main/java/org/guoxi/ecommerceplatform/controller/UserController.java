package org.guoxi.ecommerceplatform.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.guoxi.ecommerceplatform.common.Result;
import org.guoxi.ecommerceplatform.dto.LoginDTO;
import org.guoxi.ecommerceplatform.dto.RefreshTokenDTO;
import org.guoxi.ecommerceplatform.dto.RegisterDTO;
import org.guoxi.ecommerceplatform.service.UserService;
import org.guoxi.ecommerceplatform.vo.LoginVO;
import org.springframework.web.bind.annotation.*;

/**
 * 用户相关接口
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户注册
     * <p>
     * 注册成功后直接下发 token，调用方无需再调用登录接口。
     * 该接口放行在拦截器之外（此时用户尚未登录）。
     *
     * @param registerDTO 注册参数（用户名、密码、手机号）
     * @return 注册成功的登录态（token 与用户信息）
     */
    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO registerDTO) {
        return Result.success(userService.register(registerDTO));
    }

    /**
     * 用户登录
     *
     * @param loginDTO 登录参数（账号支持用户名或手机号）
     * @return 登录成功返回 token 与用户信息
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        return Result.success(userService.login(loginDTO));
    }

    /**
     * 刷新 Token：access token 过期后，用 refresh token 换取新的一对 token
     * <p>
     * 该接口放行在拦截器之外（access token 此时通常已过期），安全性由 Redis 中是否存在该 refresh token 保证。
     *
     * @param refreshTokenDTO 登录时下发的 refresh token
     * @return 新的 access token / refresh token 与用户信息
     */
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@Valid @RequestBody RefreshTokenDTO refreshTokenDTO) {
        return Result.success(userService.refresh(refreshTokenDTO.getRefreshToken()));
    }

    /**
     * 用户登出
     * <p>
     * 需携带有效 access token 请求头；请求体传 refresh token，删除后无法再刷新登录态。
     *
     * @param refreshTokenDTO 登录时下发的 refresh token
     * @return 无数据的成功响应
     */
    @PostMapping("/logout")
    public Result<Void> logout(@Valid @RequestBody RefreshTokenDTO refreshTokenDTO) {
        userService.logout(refreshTokenDTO.getRefreshToken());
        return Result.success();
    }
}
