package com.example.RideConnect.infrastructure.security.oauth2;

import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.security.jwt.JwtProperties;
import com.example.RideConnect.infrastructure.security.jwt.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * OAuth2SuccessHandler — called by Spring after OAuth2UserService successfully loads/creates a
 * user.
 *
 * <p>Responsibilities: 1. Extract the domain User from DomainOAuth2User 2. Issue our JWT token pair
 * (same as credential login) 3. Redirect the browser to the frontend with tokens in URL params
 *
 * <p>WHY extend SimpleUrlAuthenticationSuccessHandler? It provides safe redirect utilities that
 * prevent open redirect attacks. We override onAuthenticationSuccess() to add our token logic
 * before the redirect.
 *
 * <p>The redirect approach: Location: http://localhost:3000/oauth2/callback ?accessToken=eyJ...
 * &refreshToken=eyJ... &tokenType=Bearer &expiresIn=900
 *
 * <p>Frontend responsibilities: 1. Read tokens from URL params 2. Store them (localStorage, memory,
 * etc.) 3. Remove tokens from URL (history.replaceState) → prevents tokens in browser history
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

  private final JwtService jwtService;
  private final JwtProperties jwtProperties;
  private final RefreshTokenRepository refreshTokenRepository;

  @org.springframework.beans.factory.annotation.Value(
      "${app.oauth2.redirect-uri:http://localhost:3000/oauth2/callback}")
  private String frontendRedirectUri;

  @Override
  public void onAuthenticationSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException {

    DomainOAuth2User oAuth2User = (DomainOAuth2User) authentication.getPrincipal();
    User user = oAuth2User.getDomainUser();

    log.info(LogMessages.AUTH.OAUTH2_LOGIN_START(user.getAuthProvider().name(), user.getEmail()));

    // ── Issue JWT pair ─────────────────────────────────────────
    String tokenId = UUID.randomUUID().toString();
    String accessToken = jwtService.generateAccessToken(user, tokenId);
    String refreshToken = jwtService.generateRefreshToken(user.getId(), tokenId);

    // ── Persist refresh token ──────────────────────────────────
    String tokenHash = jwtService.hashToken(refreshToken);
    LocalDateTime exp = jwtService.calculateRefreshTokenExpiry();

    refreshTokenRepository.save(
        RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .tokenId(tokenId)
            .expiresAt(exp)
            .revoked(false)
            .build());

    log.info(LogMessages.AUTH.OAUTH2_SUCCESS(user.getAuthProvider().name(), user.getId()));

    // ── Build redirect URL with tokens ────────────────────────
    String redirectUrl =
        UriComponentsBuilder.fromUriString(frontendRedirectUri)
            .queryParam("accessToken", accessToken)
            .queryParam("refreshToken", refreshToken)
            .queryParam("tokenType", "Bearer")
            .queryParam("expiresIn", jwtProperties.getAccessTokenTtl() / 1000)
            .build()
            .toUriString();

    /*
     * Security note on tokens in URL params:
     *
     * Tokens in URLs appear in:
     *   - Browser history
     *   - Server access logs
     *   - Referrer headers if the page has external resources
     *
     * Mitigations:
     *   1. Frontend removes tokens from URL immediately
     *      via history.replaceState() — prevents history exposure
     *   2. Access token is short-lived (15 min) — limited exposure window
     *   3. HTTPS in production — prevents log interception
     *
     * Hardened alternative: short-lived one-time code exchange
     *   Redirect → frontend with ?code=xxx
     *   Frontend calls POST /auth/oauth2/token { code }
     *   Server exchanges code (30s TTL) for real tokens
     *   Tokens never in URL at all
     *
     * We implement the direct approach now.
     * The code exchange is a future hardening step.
     */

    getRedirectStrategy().sendRedirect(request, response, redirectUrl);
  }
}
