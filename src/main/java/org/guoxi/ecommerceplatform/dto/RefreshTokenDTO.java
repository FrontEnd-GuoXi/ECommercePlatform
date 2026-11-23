package org.guoxi.ecommerceplatform.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Refresh Token 请求参数（刷新登录态、登出共用）
 */
@Data
public class RefreshTokenDTO {

    /** 登录时下发的 refresh token */
    @NotBlank(message = "refreshToken 不能为空")
    private String refreshToken;
}
