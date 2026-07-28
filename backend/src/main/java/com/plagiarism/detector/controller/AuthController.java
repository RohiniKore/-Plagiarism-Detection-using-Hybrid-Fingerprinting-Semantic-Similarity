package com.plagiarism.detector.controller;

import com.plagiarism.detector.dto.*;
import com.plagiarism.detector.entity.UserAccount;
import com.plagiarism.detector.repository.UserAccountRepository;
import com.plagiarism.detector.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserAccountRepository userAccountRepository;

    public AuthController(AuthService authService, UserAccountRepository userAccountRepository) {
        this.authService = authService;
        this.userAccountRepository = userAccountRepository;
    }

    @PostMapping("/signup")
    public UserResponse signup(@Valid @RequestBody SignupRequest request, HttpServletRequest req, HttpServletResponse res) {
        UserAccount user = authService.signup(request, req, res);
        return UserResponse.from(user);
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest req, HttpServletResponse res) {
        UserAccount user = authService.login(request, req, res);
        return UserResponse.from(user);
    }

    @PostMapping("/google")
    public UserResponse google(@Valid @RequestBody GoogleSignInRequest request, HttpServletRequest req, HttpServletResponse res) {
        UserAccount user = authService.googleSignIn(request, req, res);
        return UserResponse.from(user);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest req, HttpServletResponse res) {
        new SecurityContextLogoutHandler().logout(req, res, SecurityContextHolder.getContext().getAuthentication());
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal AuthPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Authentication required"));
        }
        return userAccountRepository.findById(principal.userId())
                .<ResponseEntity<?>>map(user -> ResponseEntity.ok(UserResponse.from(user)))
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of("error", "Authentication required")));
    }

    @PostMapping("/forgot-password")
    public ForgotPasswordResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Map.of("message", "Password updated. You can now log in with your new password.");
    }

    @PatchMapping("/profile")
    public UserResponse updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return UserResponse.from(authService.updateProfile(principal.userId(), request));
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        authService.changePassword(principal.userId(), request);
        return Map.of("message", "Password updated.");
    }
}
