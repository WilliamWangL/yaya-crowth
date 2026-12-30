package com.yaya.growth.auth;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final WechatAuthService authService;
    private final WebAuthService webAuthService;

    public AuthController(WechatAuthService authService, WebAuthService webAuthService) {
        this.authService = authService;
        this.webAuthService = webAuthService;
    }

    @PostMapping("/wechat/login")
    public ApiResponse<WechatAuthService.LoginResult> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request.code(), request.demoOpenid()));
    }

    /** 手机 Web 端登录：演示阶段手机号可空，正式阶段替换为短信验证码校验。 */
    @PostMapping("/web/login")
    public ApiResponse<WechatAuthService.LoginResult> webLogin(@Valid @RequestBody WebLoginRequest request) {
        return ApiResponse.ok(webAuthService.login(request.phone(), request.nickname()));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        JwtService.TokenPair pair = authService.refresh(request.refreshToken());
        return ApiResponse.ok(new TokenResponse(pair.accessToken(), pair.refreshToken(), pair.expiresIn()));
    }

    public record LoginRequest(@NotBlank(message = "code 不能为空") String code, String demoOpenid) {
    }

    public record WebLoginRequest(@Size(max = 20, message = "手机号过长") String phone,
                                  @Size(max = 32, message = "昵称过长") String nickname) {
    }

    public record RefreshRequest(@NotBlank(message = "refreshToken 不能为空") String refreshToken) {
    }

    public record TokenResponse(String accessToken, String refreshToken, long expiresIn) {
    }
}
