package com.codigo.booking.service;

import com.codigo.booking.dto.request.ForgotPasswordRequest;
import com.codigo.booking.dto.request.LoginRequest;
import com.codigo.booking.dto.request.RegisterRequest;
import com.codigo.booking.dto.request.ResetPasswordRequest;
import com.codigo.booking.dto.response.LoginResponse;
import com.codigo.booking.dto.response.UserProfileResponse;
import com.codigo.booking.database.entity.User;
import com.codigo.booking.exception.BadRequestException;
import com.codigo.booking.exception.ConflictException;
import com.codigo.booking.exception.EmailVerificationException;
import com.codigo.booking.exception.ResourceNotFoundException;
import com.codigo.booking.database.repository.UserRepository;
import com.codigo.booking.auth.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final MockExternalService mockExternalService;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String PASSWORD_RESET_KEY_PREFIX = "password_reset:";

    /**
     * Register a new user. Sends verification email.
     */
    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email is already registered: " + request.getEmail());
        }

        // Generate verification token
        String verificationToken = UUID.randomUUID().toString();

        // Create user
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .emailVerified(false)
                .build();

        user = userRepository.save(user);

        // Send verification email (mock)
        boolean emailSent = mockExternalService.sendVerifyEmail(user.getEmail(), verificationToken);
        if (!emailSent) {
            log.warn("Failed to send verification email to {}, but user was created", user.getEmail());
        }

        log.info("User registered successfully: {}", user.getEmail());

        return mapToUserProfileResponse(user);
    }

    /**
     * Login user with email and password. Returns JWT token.
     * Uses Basic Authentication flow — validates credentials then returns Bearer
     * token.
     */
    public LoginResponse login(LoginRequest request) {
        // Check if user exists and email is verified
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        if (!user.getEmailVerified()) {
            throw new EmailVerificationException(
                    "Email not verified. Please verify your email before logging in.");
        }

        // Authenticate using Spring Security AuthenticationManager (Basic Auth check)
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()));

        // Generate JWT (Bearer Token for after login)
        String token = jwtTokenProvider.generateToken(authentication);

        log.info("User logged in successfully: {}", user.getEmail());

        return LoginResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getJwtExpiration())
                .user(mapToUserProfileResponse(user))
                .build();
    }

    @Transactional
    public void verifyEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Cannot find user with the provided email"));

        if (user.getEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }

        user.setEmailVerified(true);
        userRepository.save(user);
        log.info("Email verified successfully for user: {}", user.getEmail());
    }

    // Forget password and reset password flow is when user click forget password,
    // we send token to their mail
    // Token is stored in Redis with 1 hour expiry. Redis automatically deletes
    // expired tokens.
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        // Generate reset token
        String resetToken = UUID.randomUUID().toString();

        // Store token in Redis with 1 hour expiry (3600 seconds)
        String redisKey = PASSWORD_RESET_KEY_PREFIX + resetToken;
        redisTemplate.opsForValue().set(redisKey, user.getId(), 1, TimeUnit.HOURS);

        // Send password reset email (mock)
        boolean emailSent = mockExternalService.sendPasswordResetEmail(user.getEmail(), resetToken);
        if (!emailSent) {
            log.warn("Failed to send password reset email to {}", user.getEmail());
        }

        log.info("Password reset token generated for user: {}", user.getEmail());
    }

    // Reset password using token from Redis
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match");
        }

        // Retrieve user ID from Redis using reset token
        String redisKey = PASSWORD_RESET_KEY_PREFIX + request.getToken();
        Object userIdObj = redisTemplate.opsForValue().get(redisKey);

        if (userIdObj == null) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        Long userId = ((Number) userIdObj).longValue();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId.toString()));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Delete the token from Redis after successful reset
        redisTemplate.delete(redisKey);

        log.info("Password reset successfully for user: {}", user.getEmail());
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .phone(user.getPhone())
                .emailVerified(user.getEmailVerified())
                .build();
    }
}
