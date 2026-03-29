package com.codigo.booking.controller;

import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.request.ChangePasswordRequest;
import com.codigo.booking.dto.request.UpdateProfileRequest;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.UserProfileResponse;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "User profile management")
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final IUserBusiness userBusiness;

    @GetMapping("/profile")
    @Operation(summary = "Get user profile",
            description = "Get the current authenticated user's profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile() {
        Long userId = userBusiness.getCurrentUserId();
        UserProfileResponse response = userBusiness.getProfile(userId);
        return ResponseEntity.ok(ResponseUtil.success(response));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user profile",
            description = "Update user's name and phone number")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = userBusiness.getCurrentUserId();
        UserProfileResponse response = userBusiness.updateProfile(userId, request);
        return ResponseEntity.ok(ResponseUtil.success("Profile updated successfully", response));
    }

    @PutMapping("/change-password")
    @Operation(summary = "Change password",
            description = "Change user's password (requires current password)")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long userId = userBusiness.getCurrentUserId();
        userBusiness.changePassword(userId, request);
        return ResponseEntity.ok(ResponseUtil.success("Password changed successfully"));
    }
}
