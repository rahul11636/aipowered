package com.docuai.controller;

import com.docuai.dto.response.ApiResponse;
import com.docuai.dto.response.AuthResponse;
import com.docuai.entity.User;
import com.docuai.exception.AppException;
import com.docuai.repository.UserRepository;
import com.docuai.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile management")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<ApiResponse<AuthResponse.UserInfo>> getMe() {
        String email = SecurityUtils.getCurrentUserEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException("User not found", HttpStatus.NOT_FOUND));

        return ResponseEntity.ok(ApiResponse.success(toUserInfo(user)));
    }

    @PutMapping("/me")
    @Operation(summary = "Update user profile")
    public ResponseEntity<ApiResponse<AuthResponse.UserInfo>> updateMe(
            @RequestBody Map<String, String> updates) {
        String email = SecurityUtils.getCurrentUserEmail();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException("User not found", HttpStatus.NOT_FOUND));

        if (updates.containsKey("fullName")) {
            String name = updates.get("fullName").trim();
            if (name.length() >= 2) user.setFullName(name);
        }

        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("Profile updated", toUserInfo(user)));
    }

    @GetMapping("/me/stats")
    @Operation(summary = "Get user statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        String userId = SecurityUtils.getCurrentUserId();
        // Stats would be aggregated from repos in production
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "userId", userId,
                "message", "Stats available via document and conversation endpoints"
        )));
    }

    private AuthResponse.UserInfo toUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .roles(user.getRoles().stream().map(Enum::name).collect(Collectors.toSet()))
                .createdAt(user.getCreatedAt())
                .build();
    }
}
