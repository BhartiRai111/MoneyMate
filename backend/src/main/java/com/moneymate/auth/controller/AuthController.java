package com.moneymate.auth.controller;

import com.moneymate.auth.dto.AuthResponse;
import com.moneymate.auth.dto.EmailRequest;
import com.moneymate.auth.dto.LoginRequest;
import com.moneymate.auth.dto.RegisterRequest;
import com.moneymate.auth.dto.ResetPasswordRequest;
import com.moneymate.auth.dto.VerifyOtpRequest;
import com.moneymate.auth.service.AuthService;
import com.moneymate.common.response.MessageResponse;
import com.moneymate.config.AppProperties;
import com.moneymate.security.JwtService;
import com.moneymate.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** The cookie is only sent to /api/auth/* (refresh + logout), never to normal API calls. */
    public static final String COOKIE_NAME = "refresh_token";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthService authService;
    private final JwtService jwtService;
    private final AppProperties props;

    public AuthController(AuthService authService, JwtService jwtService, AppProperties props) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.props = props;
    }

    @PostMapping("/register")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Account created. Enter the code we emailed you to verify your email."));
    }

    @PostMapping("/verify-otp")
    public MessageResponse verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        authService.verifyEmail(request.email(), request.otp());
        return new MessageResponse("Email verified. You can log in now.");
    }

    @PostMapping("/resend-otp")
    public MessageResponse resendOtp(@Valid @RequestBody EmailRequest request) {
        authService.resendOtp(request.email());
        return new MessageResponse("If this email needs verification, a new code has been sent.");
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        AuthService.LoginResult result = authService.login(request, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
        setRefreshCookie(response, result.refreshToken());
        return toAuthResponse(result);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@CookieValue(name = COOKIE_NAME, required = false) String refreshToken,
                                HttpServletRequest http, HttpServletResponse response) {
        AuthService.LoginResult result = authService.refresh(refreshToken, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
        setRefreshCookie(response, result.refreshToken());
        return toAuthResponse(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE_NAME, required = false) String refreshToken,
                                       HttpServletResponse response) {
        authService.logout(refreshToken);
        clearRefreshCookie(response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody EmailRequest request) {
        authService.forgotPassword(request.email());
        return new MessageResponse("If an account exists for this email, a reset code has been sent.");
    }

    @PostMapping("/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return new MessageResponse("Password updated. You can log in with the new password.");
    }

    private AuthResponse toAuthResponse(AuthService.LoginResult result) {
        return new AuthResponse(jwtService.createAccessToken(result.user()), jwtService.accessTtlSeconds(),
                UserResponse.from(result.user()));
    }

    private void setRefreshCookie(HttpServletResponse response, String value) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildCookie(value, props.jwt().refreshTtl()).toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, buildCookie("", Duration.ZERO).toString());
    }

    private ResponseCookie buildCookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(props.cookie().secure())
                .sameSite(props.cookie().sameSite())
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
