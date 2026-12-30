package com.yaya.growth.user;

import com.yaya.growth.common.BizException;
import com.yaya.growth.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final SysUserMapper userMapper;

    public UserService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public SysUser requireUser(long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        return user;
    }
}
