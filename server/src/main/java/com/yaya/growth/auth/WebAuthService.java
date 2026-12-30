package com.yaya.growth.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.security.JwtService;
import com.yaya.growth.user.SysUser;
import com.yaya.growth.user.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 手机 Web 端登录。
 *
 * <p>Web 端无法走微信 code2session，演示阶段使用手机号（或空手机号）落一个
 * sys_user 账号并签发同一套 JWT；正式阶段接入短信验证码后只需替换
 * verifyCode 校验，不改变登录返回结构。</p>
 */
@Service
public class WebAuthService {

    private final SysUserMapper userMapper;
    private final JwtService jwtService;
    private final boolean demoLogin;

    public WebAuthService(SysUserMapper userMapper,
                          JwtService jwtService,
                          @Value("${app.web.demo-login:true}") boolean demoLogin) {
        this.userMapper = userMapper;
        this.jwtService = jwtService;
        this.demoLogin = demoLogin;
    }

    @Transactional
    public WechatAuthService.LoginResult login(String phone, String nickname) {
        String account = phone == null || phone.isBlank() ? null : phone.trim();
        if (account != null && !account.matches("\\d{6,20}")) {
            throw BizException.badRequest("手机号格式不正确");
        }
        if (!demoLogin && account == null) {
            throw new BizException(ErrorCode.UNAVAILABLE, "Web 端登录需要短信验证码");
        }

        SysUser user = account == null ? null : userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getPhone, account)
                .last("LIMIT 1"));
        if (user == null) {
            user = new SysUser();
            user.setNickname(nickname == null || nickname.isBlank() ? defaultNickname(account) : nickname.trim());
            user.setPhone(account);
            user.setStatus("ACTIVE");
            userMapper.insert(user);
        }
        JwtService.TokenPair pair = jwtService.issue(user.getId(), null);
        return new WechatAuthService.LoginResult(pair.accessToken(), pair.refreshToken(), pair.expiresIn(),
                new WechatAuthService.UserBrief(user.getId(), user.getNickname(), user.getAvatarUrl()));
    }

    private String defaultNickname(String account) {
        if (account == null) {
            return "芽芽用户";
        }
        String suffix = account.length() >= 4 ? account.substring(account.length() - 4) : account;
        return "芽芽用户" + suffix;
    }
}
