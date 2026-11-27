package org.guoxi.ecommerceplatform.service.impl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.guoxi.ecommerceplatform.common.BusinessException;
import org.guoxi.ecommerceplatform.common.RefreshTokenStore;
import org.guoxi.ecommerceplatform.dto.LoginDTO;
import org.guoxi.ecommerceplatform.dto.RegisterDTO;
import org.guoxi.ecommerceplatform.entity.User;
import org.guoxi.ecommerceplatform.enums.ResultCode;
import org.guoxi.ecommerceplatform.mapper.UserMapper;
import org.guoxi.ecommerceplatform.service.UserService;
import org.guoxi.ecommerceplatform.util.JwtUtils;
import org.guoxi.ecommerceplatform.vo.LoginVO;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户业务实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RefreshTokenStore refreshTokenStore;

    @Override
    public LoginVO register(RegisterDTO registerDTO) {
        // 1. 唯一性校验：用户名与手机号各自独立判断，便于前端精确定位错误字段
        if (userMapper.existsByUsername(registerDTO.getUsername())) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }
        if (userMapper.existsByPhone(registerDTO.getPhone())) {
            throw new BusinessException(ResultCode.PHONE_EXISTS);
        }

        // 2. 落库：密码 BCrypt 加密后存储，初始状态为正常（1）
        User user = User.builder()
                .username(registerDTO.getUsername())
                .password(passwordEncoder.encode(registerDTO.getPassword()))
                .phone(registerDTO.getPhone())
                .status(1)
                .build();
        userMapper.insert(user);

        // 3. 注册成功直接签发 token，免掉用户再登录一次
        return issueTokens(user);
    }

    @Override
    public LoginVO login(LoginDTO loginDTO) {
        // 1. 按账号查询用户：DAO 内部按 username 或 phone 任一匹配
        User user = userMapper.selectByAccount(loginDTO.getAccount());

        // 2. 用户不存在：统一提示"用户不存在或密码错误"，避免暴露账号是否注册
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 3. 校验密码：明文与数据库中的 BCrypt 密文比对
        if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 4. 校验账号状态（1-正常），禁用账号不签发 Token
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }

        // 5. 签发 access / refresh token 并组装响应（不下发 password）
        return issueTokens(user);
    }

    @Override
    public LoginVO refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtUtils.parseToken(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        // 必须是 refresh 类型，且仍存在于 Redis（未登出、未轮换）
        if (!jwtUtils.isRefreshToken(claims) || !refreshTokenStore.exists(refreshToken)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        // 刷新前重新确认账号状态，禁用账号不能靠旧 refresh token 续命
        User user = userMapper.selectById(Long.valueOf(claims.getSubject()));
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }

        // 轮换：旧 refresh token 立即作废，防止被重复使用
        refreshTokenStore.remove(refreshToken);
        return issueTokens(user);
    }

    @Override
    public void logout(String refreshToken) {
        // 删除后该 refresh token 无法再换取 access token，access token 到期后登录态自然结束
        refreshTokenStore.remove(refreshToken);
    }

    /** 签发 access + refresh token，并把 refresh token 落入 Redis 以便登出/轮换时失效 */
    private LoginVO issueTokens(User user) {
        String token = jwtUtils.generateToken(user.getId(), user.getUsername());
        String refreshToken = jwtUtils.generateRefreshToken(user.getId(), user.getUsername());
        refreshTokenStore.save(refreshToken, user.getId(), jwtUtils.getRefreshExpiration());
        return LoginVO.builder()
                .token(token)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .username(user.getUsername())
                .phone(user.getPhone())
                .build();
    }
}
