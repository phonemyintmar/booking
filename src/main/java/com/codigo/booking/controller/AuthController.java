package com.codigo.booking.controller;

import com.codigo.booking.dto.request.*;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.LoginResponse;
import com.codigo.booking.dto.response.UserProfileResponse;
import com.codigo.booking.service.AuthService;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, and password management")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user",
            description = "Register a new user account. A verification email will be sent.")
    public ResponseEntity<ApiResponse<UserProfileResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserProfileResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseUtil.success("Registration successful. Please verify your email.", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Login",
            description = "Authenticate with email and password (Basic Auth). Returns a Bearer JWT token.")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ResponseUtil.success("Login successful", response));
    }


    // Verify email is just put email in the body and request
    // then it will be verified so that we can test,
    // because mail is mocked
    @PostMapping("/verify-email")
    @Operation(summary = "Verify email",
            description = "Verify user's email address using the token sent to their email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestBody VerifyRequest req) {
        authService.verifyEmail(req.getEmail());
        return ResponseEntity.ok(ResponseUtil.success("Email verified successfully"));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Forgot password",
            description = "Request a password reset email")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(
                ResponseUtil.success("Password reset instructions sent to your email"));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password",
            description = "Reset password via email")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ResponseUtil.success("Password reset successfully"));
    }
}
