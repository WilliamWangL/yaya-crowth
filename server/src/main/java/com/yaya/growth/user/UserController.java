package com.yaya.growth.user;

import com.yaya.growth.common.ApiResponse;
import com.yaya.growth.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfile> me() {
        SysUser user = userService.requireUser(CurrentUser.id());
        return ApiResponse.ok(new UserProfile(user.getId(), user.getNickname(), user.getAvatarUrl(), user.getPhone()));
    }

    public record UserProfile(Long id, String nickname, String avatarUrl, String phone) {
    }
}
