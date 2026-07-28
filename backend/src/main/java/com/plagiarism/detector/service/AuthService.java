package com.plagiarism.detector.service;

import com.plagiarism.detector.config.AppProperties;
import com.plagiarism.detector.dto.*;
import com.plagiarism.detector.entity.PasswordResetToken;
import com.plagiarism.detector.entity.UserAccount;
import com.plagiarism.detector.repository.PasswordResetTokenRepository;
import com.plagiarism.detector.repository.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final long RESET_TOKEN_VALIDITY_HOURS = 1;

    private final UserAccountRepository userAccountRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;
    private final GoogleAuthClient googleAuthClient;
    private final AppProperties appProperties;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            SecurityContextRepository securityContextRepository,
            GoogleAuthClient googleAuthClient,
            AppProperties appProperties
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
        this.googleAuthClient = googleAuthClient;
        this.appProperties = appProperties;
    }

    public UserAccount signup(SignupRequest request, HttpServletRequest req, HttpServletResponse res) {
        userAccountRepository.findByEmail(request.email()).ifPresent(existing -> {
            throw new EmailAlreadyRegisteredException(request.email());
        });
        UserAccount user = new UserAccount();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName());
        UserAccount saved = userAccountRepository.save(user);
        establishSession(saved, req, res);
        return saved;
    }

    public UserAccount login(LoginRequest request, HttpServletRequest req, HttpServletResponse res) {
        UserAccount user = userAccountRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        establishSession(user, req, res);
        return user;
    }

    public UserAccount googleSignIn(GoogleSignInRequest request, HttpServletRequest req, HttpServletResponse res) {
        GoogleAuthClient.GoogleIdentity identity = googleAuthClient.verify(request.idToken());

        UserAccount user = userAccountRepository.findByGoogleSub(identity.sub())
                .or(() -> userAccountRepository.findByEmail(identity.email()))
                .orElseGet(() -> {
                    UserAccount created = new UserAccount();
                    created.setEmail(identity.email());
                    created.setDisplayName(identity.name() != null ? identity.name() : identity.email());
                    return created;
                });
        user.setGoogleSub(identity.sub());
        UserAccount saved = userAccountRepository.save(user);
        establishSession(saved, req, res);
        return saved;
    }

    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String genericMessage = "If an account with that email exists, a reset link has been generated.";
        return userAccountRepository.findByEmail(request.email())
                .map(user -> {
                    PasswordResetToken resetToken = new PasswordResetToken();
                    resetToken.setUserId(user.getId());
                    resetToken.setToken(UUID.randomUUID().toString());
                    resetToken.setExpiresAt(Instant.now().plus(RESET_TOKEN_VALIDITY_HOURS, ChronoUnit.HOURS));
                    passwordResetTokenRepository.save(resetToken);

                    String link = appProperties.getFrontendBaseUrl() + "/?resetToken=" + resetToken.getToken();
                    // Dev-mode: no email provider configured, so the link is returned/logged
                    // directly instead of emailed. Swap this for real email delivery later.
                    System.out.println("[password-reset] link for " + user.getEmail() + ": " + link);
                    return new ForgotPasswordResponse(genericMessage, link);
                })
                .orElseGet(() -> new ForgotPasswordResponse(genericMessage, null));
    }

    public UserAccount updateProfile(Long userId, UpdateProfileRequest request) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(InvalidCredentialsException::new);
        user.setDisplayName(request.displayName());
        return userAccountRepository.save(user);
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(InvalidCredentialsException::new);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userAccountRepository.save(user);
    }

    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.token())
                .orElseThrow(InvalidResetTokenException::new);
        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidResetTokenException();
        }
        UserAccount user = userAccountRepository.findById(resetToken.getUserId())
                .orElseThrow(InvalidResetTokenException::new);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userAccountRepository.save(user);
        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }

    /**
     * Manually establishes an authenticated session. Required because Spring
     * Security 6's SecurityContextHolderFilter only *loads* the context on
     * incoming requests -- it does not auto-save context changes made during
     * a request, so a custom (non-form-login) auth endpoint must persist it
     * itself via the SecurityContextRepository.
     */
    private void establishSession(UserAccount user, HttpServletRequest req, HttpServletResponse res) {
        AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getEmail());
        Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, req, res);
    }
}
