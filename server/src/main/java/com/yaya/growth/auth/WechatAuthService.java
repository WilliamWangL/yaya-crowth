package com.yaya.growth.auth;

import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.security.JwtService;
import com.yaya.growth.user.SysUser;
import com.yaya.growth.user.SysUserWechat;
import com.yaya.growth.user.mapper.SysUserMapper;
import com.yaya.growth.user.mapper.SysUserWechatMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WechatAuthService {

    private final SysUserMapper userMapper;
    private final SysUserWechatMapper wechatMapper;
    private final JwtService jwtService;
    private final boolean demoMode;

    public WechatAuthService(SysUserMapper userMapper,
                             SysUserWechatMapper wechatMapper,
                             JwtService jwtService,
                             @Value("${app.wechat.demo-mode:true}") boolean demoMode) {
        this.userMapper = userMapper;
        this.wechatMapper = wechatMapper;
        this.jwtService = jwtService;
        this.demoMode = demoMode;
    }

    @Transactional
    public LoginResult login(String code, String demoOpenid) {
        String openid = resolveOpenid(code, demoOpenid);
        SysUserWechat binding = wechatMapper.selectOne(
                Wrappers.<SysUserWechat>lambdaQuery().eq(SysUserWechat::getOpenid, openid));
        SysUser user;
        if (binding == null) {
            user = new SysUser();
            user.setNickname(defaultNickname(openid));
            user.setStatus("ACTIVE");
            userMapper.insert(user);
            binding = new SysUserWechat();
            binding.setUserId(user.getId());
            binding.setOpenid(openid);
            wechatMapper.insert(binding);
        } else {
            user = userMapper.selectById(binding.getUserId());
            if (user == null) {
                throw new BizException(ErrorCode.INTERNAL, "用户数据异常，请联系客服");
            }
        }
        JwtService.TokenPair pair = jwtService.issue(user.getId(), openid);
        return new LoginResult(pair.accessToken(), pair.refreshToken(), pair.expiresIn(),
                new UserBrief(user.getId(), user.getNickname(), user.getAvatarUrl()));
    }

    public JwtService.TokenPair refresh(String refreshToken) {
        try {
            Claims claims = jwtService.parse(refreshToken);
            if (!JwtService.TYPE_REFRESH.equals(claims.get("typ", String.class))) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            long userId = Long.parseLong(claims.getSubject());
            SysUser user = userMapper.selectById(userId);
            if (user == null) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            return jwtService.issue(userId, null);
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
    }

    private String resolveOpenid(String code, String demoOpenid) {
        if (demoMode) {
            if (demoOpenid != null && !demoOpenid.isBlank()) {
                return demoOpenid.trim();
            }
            return "demo_openid";
        }
        // 正式模式：调用微信 code2session（需接入小程序 AppID/Secret，此处保留扩展点）
        throw new BizException(ErrorCode.UNAVAILABLE, "微信登录尚未配置，当前仅支持演示登录");
    }

    private String defaultNickname(String openid) {
        String suffix = openid.length() >= 4 ? openid.substring(openid.length() - 4) : openid;
        return "芽芽用户" + suffix;
    }

    public record LoginResult(String accessToken, String refreshToken, long expiresIn, UserBrief user) {
    }

    public record UserBrief(Long id, String nickname, String avatarUrl) {
    }
}
