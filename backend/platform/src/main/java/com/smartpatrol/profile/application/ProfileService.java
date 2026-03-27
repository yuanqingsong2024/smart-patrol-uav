package com.smartpatrol.profile.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.auth.application.AuthService;
import com.smartpatrol.auth.domain.AuthUser;
import com.smartpatrol.profile.api.ProfileDtos;
import com.smartpatrol.profile.domain.ProfileUser;
import com.smartpatrol.profile.infrastructure.ProfileUserMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?\\d{7,15}$");

    private final ProfileUserMapper profileUserMapper;
    private final AuthService authService;

    public ProfileService(ProfileUserMapper profileUserMapper, AuthService authService) {
        this.profileUserMapper = profileUserMapper;
        this.authService = authService;
    }

    public ProfileUser getProfile(String userId) {
        return ensureProfile(userId);
    }

    @Transactional
    public ProfileUser updateProfile(String userId, ProfileDtos.UpdateProfileRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        ProfileUser profile = ensureProfile(userId);
        String name = normalize(request.name());
        if (name == null || name.isBlank()) {
            name = normalize(profile.getName());
        }
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "name required", null);
        }
        String email = normalize(request.email());
        if (email != null && !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid email", email);
        }
        String phone = normalize(request.phone());
        if (phone != null) {
            phone = phone.replaceAll("[\\s-]", "");
            if (!PHONE_PATTERN.matcher(phone).matches()) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "invalid phone", phone);
            }
        }
        profile.setName(name);
        profile.setEmail(email);
        profile.setPhone(phone);
        profileUserMapper.updateById(profile);
        authService.updateDisplayName(userId, name);
        return profile;
    }

    @Transactional
    public void changePassword(String userId, ProfileDtos.ChangePasswordRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "request required", null);
        }
        String oldPassword = request.oldPassword();
        String newPassword = request.newPassword();
        if (oldPassword == null || newPassword == null || oldPassword.isBlank() || newPassword.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "password required", null);
        }
        if (oldPassword.equals(newPassword)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "password unchanged", null);
        }
        validatePasswordStrength(newPassword);
        authService.updatePassword(userId, oldPassword, newPassword);
    }

    private ProfileUser ensureProfile(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "userId required", null);
        }
        LambdaQueryWrapper<ProfileUser> wrapper = new LambdaQueryWrapper<ProfileUser>()
            .eq(ProfileUser::getUserId, userId)
            .last("limit 1");
        ProfileUser profile = profileUserMapper.selectOne(wrapper);
        if (profile != null) {
            return profile;
        }
        ProfileUser created = new ProfileUser();
        created.setUserId(userId);
        created.setName(resolveName(userId));
        profileUserMapper.insert(created);
        return created;
    }

    private String resolveName(String userId) {
        try {
            AuthUser user = authService.getUser(userId);
            return normalize(user == null ? null : user.name());
        } catch (ApiException ex) {
            return userId;
        }
    }

    private void validatePasswordStrength(String password) {
        if (password.length() < 8) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "password too short", null);
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char ch : password.toCharArray()) {
            if (Character.isLetter(ch)) {
                hasLetter = true;
            } else if (Character.isDigit(ch)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "password too weak", null);
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
