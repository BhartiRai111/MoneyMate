package com.moneymate.user.controller;

import static com.moneymate.auth.controller.AuthController.COOKIE_NAME;

import com.moneymate.common.response.MessageResponse;
import com.moneymate.user.dto.ChangePasswordRequest;
import com.moneymate.user.dto.SessionResponse;
import com.moneymate.user.dto.UpdateProfileRequest;
import com.moneymate.user.dto.UserResponse;
import com.moneymate.user.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The user id always comes from the verified JWT ("sub"), never from the request. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getMe(userId(jwt));
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateMe(userId(jwt), request);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request,
                                          @CookieValue(name = COOKIE_NAME, required = false) String refreshToken) {
        userService.changePassword(userId(jwt), request, refreshToken);
        return new MessageResponse("Password changed. Other devices have been logged out.");
    }

    @GetMapping("/sessions")
    public List<SessionResponse> sessions(@AuthenticationPrincipal Jwt jwt,
                                          @CookieValue(name = COOKIE_NAME, required = false) String refreshToken) {
        return userService.sessions(userId(jwt), refreshToken);
    }

    @DeleteMapping("/sessions/others")
    public ResponseEntity<Void> revokeOthers(@AuthenticationPrincipal Jwt jwt,
                                             @CookieValue(name = COOKIE_NAME, required = false) String refreshToken) {
        userService.revokeOthers(userId(jwt), refreshToken);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> revokeSession(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        userService.revokeSession(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
