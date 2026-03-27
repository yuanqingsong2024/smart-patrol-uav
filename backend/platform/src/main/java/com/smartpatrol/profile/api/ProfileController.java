package com.smartpatrol.profile.api;

import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.profile.application.ProfileService;
import com.smartpatrol.profile.domain.ProfileUser;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {
    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<ProfileDtos.ProfileResponse> getProfile() {
        String userId = StpUtil.getLoginIdAsString();
        ProfileUser profile = profileService.getProfile(userId);
        return ApiResponse.ok(ProfileDtos.ProfileResponse.from(profile));
    }

    @PutMapping
    public ApiResponse<ProfileDtos.ProfileResponse> updateProfile(
        @Valid @RequestBody ProfileDtos.UpdateProfileRequest request
    ) {
        String userId = StpUtil.getLoginIdAsString();
        ProfileUser profile = profileService.updateProfile(userId, request);
        return ApiResponse.ok(ProfileDtos.ProfileResponse.from(profile));
    }

    @PostMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ProfileDtos.ChangePasswordRequest request) {
        String userId = StpUtil.getLoginIdAsString();
        profileService.changePassword(userId, request);
        return ApiResponse.ok(null);
    }
}
