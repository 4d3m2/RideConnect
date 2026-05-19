package com.example.RideConnect.infrastructure.security.oauth2;

import com.example.RideConnect.application.port.RefreshTokenRepository;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.domain.entity.RefreshToken;
import com.example.RideConnect.domain.entity.User;
import com.example.RideConnect.infrastructure.security.CookieService;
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
  private final RefreshTokenRepository refreshTokenRepository;
  private final CookieService cookieService;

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

    // ── Set cookies instead of URL params ─────────────────────
    cookieService.setTokenCookies(response, accessToken, refreshToken);
    /*
     * Tokens are now in httpOnly cookies — never in the URL.
     * This replaces the code exchange hardening we planned for Redis.
     * httpOnly cookies are strictly better for browser clients:
     *   - JS cannot read them (XSS protection)
     *   - Never appear in browser history (URL interception eliminated)
     *   - Never appear in server logs (access log interception eliminated)
     *   - Never appear in Referrer headers
     */

    log.info(LogMessages.AUTH.OAUTH2_SUCCESS(user.getAuthProvider().name(), user.getId()));

    // ── Redirect to frontend — no tokens in URL ───────────────
    String redirectUrl =
        UriComponentsBuilder.fromUriString(frontendRedirectUri)
            .queryParam("oauth2", "success")
            /*
             * Simple signal to the frontend: OAuth2 worked.
             * Frontend calls GET /api/v1/users/me to get the user.
             * No tokens in the URL — zero exposure.
             */
            .build()
            .toUriString();

    getRedirectStrategy().sendRedirect(request, response, redirectUrl);
  }
}
