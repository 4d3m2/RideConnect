package com.example.RideConnect.api.controller;

import com.example.RideConnect.api.exception.UnauthorizedException;
import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.dto.response.UserResponseDto;
import com.example.RideConnect.application.service.AuthResult;
import com.example.RideConnect.application.service.AuthService;
import com.example.RideConnect.common.ApiRoutes;
import com.example.RideConnect.common.annotation.RateLimit;
import com.example.RideConnect.common.ratelimit.RateLimitScope;
import com.example.RideConnect.infrastructure.mapper.UserMapper;
import com.example.RideConnect.infrastructure.redis.RateLimiterService;
import com.example.RideConnect.infrastructure.security.CookieService;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiRoutes.AUTH_BASE)
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;
  private final CookieService cookieService;
  private final UserMapper userMapper;
  private final RateLimiterService rateLimiterService;

  // ── POST /api/v1/auth/register ────────────────────────────────
  @PostMapping("/register")
  public ResponseEntity<MessageResponseDto> register(@Valid @RequestBody RegisterRequestDto dto) {
    return ResponseEntity.ok(authService.register(dto));
  }

  // ── POST /api/v1/auth/verify-email ────────────────────────────
  @PostMapping("/verify-email")
  public ResponseEntity<MessageResponseDto> verifyEmail(@RequestParam String token) {
    /*
     * Token comes as a query parameter: /verify-email?token=xxx
     *
     * The frontend reads it from the URL after the user clicks
     * the email link and calls this endpoint.
     *
     * WHY @RequestParam and not @RequestBody?
     * The verification link in the email is a GET link that the
     * frontend intercepts. The frontend then sends the token.
     * Query param is the simplest contract for the frontend.
     */
    return ResponseEntity.ok(authService.verifyEmail(token));
  }

  // ── POST /api/v1/auth/login ───────────────────────────────────
  @PostMapping("/login")
  @RateLimit(
      scope = RateLimitScope.IP,
      limit = 5,
      windowSeconds = 300,
      failClosed = false,
      message = "Too many login attempts. Please try again in 5 minutes.")
  public ResponseEntity<UserResponseDto> login(
      @Valid @RequestBody LoginRequestDto dto, HttpServletResponse response) {

    AuthResult result = authService.login(dto);

    // Set tokens as httpOnly cookies — never in response body
    cookieService.setTokenCookies(response, result.accessToken(), result.refreshToken());

    // Return only the user — frontend populates its state from this
    return ResponseEntity.ok(userMapper.toResponse(result.user()));
  }

  // ── POST /api/v1/auth/refresh ─────────────────────────────────
  @PostMapping("/refresh")
  public ResponseEntity<UserResponseDto> refresh(
      HttpServletRequest request, HttpServletResponse response) {

    String rawRefreshToken = requireRefreshToken(request, response);
    AuthResult result = authService.refresh(rawRefreshToken);
    cookieService.setTokenCookies(response, result.accessToken(), result.refreshToken());
    return ResponseEntity.ok(userMapper.toResponse(result.user()));
  }

  // ── POST /api/v1/auth/logout ──────────────────────────────────
  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<MessageResponseDto> logout(
      @AuthenticationPrincipal AuthenticatedUser principal, HttpServletResponse response) {

    MessageResponseDto result = authService.logout(principal.getUserId(), principal.getTokenId());
    cookieService.clearTokenCookies(response);
    return ResponseEntity.ok(result);
  }

  // ── POST /api/v1/auth/change-password ─────────────────────────
  /*
   * Protected — requires valid access token.
   * userId and tokenId come from the JWT principal,
   * not from the request body — prevents IDOR attacks.
   */
  @PostMapping("/change-password")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<MessageResponseDto> changePassword(
      @AuthenticationPrincipal AuthenticatedUser principal,
      @Valid @RequestBody ChangePasswordRequestDto dto,
      HttpServletResponse response) {

    MessageResponseDto result =
        authService.changePassword(principal.getUserId(), principal.getTokenId(), dto);
    cookieService.clearTokenCookies(response);
    return ResponseEntity.ok(result);
  }

  // ── POST /api/v1/auth/request-reset ───────────────────────────
  /*
   * Public — unauthenticated.
   * Only takes an email address.
   * Always returns the same success message.
   */
  @PostMapping("/request-reset")
  @RateLimit(
      scope = RateLimitScope.EMAIL,
      limit = 3,
      windowSeconds = 3600,
      failClosed = false,
      message = "Too many reset requests for this email. Please try again in 5 minutes.")
  public ResponseEntity<MessageResponseDto> requestPasswordReset(
      @RequestParam @Email String email) {
    return ResponseEntity.ok(authService.requestPasswordReset(email));
  }

  // ── POST /api/v1/auth/reset-password ──────────────────────────
  /*
   * Public — token IS the authentication.
   * Token + new password in body.
   */
  @PostMapping("/reset-password")
  public ResponseEntity<MessageResponseDto> resetPassword(
      @Valid @RequestBody ResetPasswordRequestDto dto, HttpServletResponse response) {

    MessageResponseDto result = authService.resetPassword(dto);
    cookieService.clearTokenCookies(response);
    return ResponseEntity.ok(result);
  }

  // Private Helper

  private String requireRefreshToken(HttpServletRequest request, HttpServletResponse response) {

    String token = cookieService.extractRefreshToken(request);

    if (token == null || token.isBlank()) {
      cookieService.clearTokenCookies(response);
      throw new UnauthorizedException("Session expired. Please log in again.");
    }

    return token;
  }

  private String extractClientIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      return forwarded.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }
}
