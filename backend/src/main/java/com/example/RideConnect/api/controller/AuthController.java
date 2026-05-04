package com.example.RideConnect.api.controller;

import com.example.RideConnect.application.dto.request.*;
import com.example.RideConnect.application.dto.response.AuthTokensResponseDto;
import com.example.RideConnect.application.dto.response.MessageResponseDto;
import com.example.RideConnect.application.service.AuthService;
import com.example.RideConnect.common.ApiRoutes;
import com.example.RideConnect.infrastructure.security.jwt.AuthenticatedUser;
import jakarta.validation.Valid;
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
  public ResponseEntity<AuthTokensResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
    return ResponseEntity.ok(authService.login(dto));
  }

  // ── POST /api/v1/auth/refresh ─────────────────────────────────
  @PostMapping("/refresh")
  public ResponseEntity<AuthTokensResponseDto> refresh(@Valid @RequestBody RefreshRequestDto dto) {
    return ResponseEntity.ok(authService.refresh(dto));
  }

  // ── POST /api/v1/auth/logout ──────────────────────────────────
  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<MessageResponseDto> logout(
      @AuthenticationPrincipal AuthenticatedUser principal) {
    /*
     * @AuthenticationPrincipal injects our AuthenticatedUser
     * directly — no manual SecurityContextHolder.getContext() needed.
     *
     * principal.getUserId()  → UUID of the authenticated user
     * principal.getTokenId() → tokenId from the JWT claims
     *                          → used to find + revoke the refresh token
     *
     * The client only sends the access token (Authorization header).
     * We extract the tokenId from it via the principal.
     * No need for the client to send the refresh token on logout.
     */
    return ResponseEntity.ok(authService.logout(principal.getUserId(), principal.getTokenId()));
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
      @Valid @RequestBody ChangePasswordRequestDto dto) {

    return ResponseEntity.ok(
        authService.changePassword(principal.getUserId(), principal.getTokenId(), dto));
  }

  // ── POST /api/v1/auth/request-reset ───────────────────────────
  /*
   * Public — unauthenticated.
   * Only takes an email address.
   * Always returns the same success message.
   */
  @PostMapping("/request-reset")
  public ResponseEntity<MessageResponseDto> requestPasswordReset(
      @RequestParam @jakarta.validation.constraints.Email String email) {

    return ResponseEntity.ok(authService.requestPasswordReset(email));
  }

  // ── POST /api/v1/auth/reset-password ──────────────────────────
  /*
   * Public — token IS the authentication.
   * Token + new password in body.
   */
  @PostMapping("/reset-password")
  public ResponseEntity<MessageResponseDto> resetPassword(
      @Valid @RequestBody ResetPasswordRequestDto dto) {

    return ResponseEntity.ok(authService.resetPassword(dto));
  }
}
