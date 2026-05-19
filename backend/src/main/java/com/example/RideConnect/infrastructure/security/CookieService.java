package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.infrastructure.security.jwt.JwtProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

/**
 * CookieService — manages httpOnly cookie lifecycle for JWT tokens.
 *
 * <p>Cookie strategy:
 *
 * <p>ACCESS TOKEN cookie: name: "accessToken" path: "/" — sent to ALL endpoints (needed for every
 * API call) maxAge: 15 minutes (matches JWT TTL) httpOnly: true — JS cannot read it sameSite:
 * Strict — not sent on cross-site requests (CSRF prevention)
 *
 * <p>REFRESH TOKEN cookie: name: "refreshToken" path: "/api/v1/auth/refresh" — sent ONLY to the
 * refresh endpoint maxAge: 7 days (matches JWT TTL) httpOnly: true sameSite: Strict
 *
 * <p>WHY restrict refresh token path? Principle of least privilege — the refresh token is
 * long-lived and sensitive. By scoping it to /api/v1/auth/refresh, the browser only sends it to
 * that specific endpoint. Even if another endpoint is compromised, it never sees the refresh token
 * in the request.
 *
 * <p>WHY SameSite=Strict over SameSite=Lax? Lax allows cookies on top-level navigation (clicking
 * links). Strict sends cookies ONLY when the origin exactly matches. For an API backend, Strict is
 * always the right choice — we don't need cookies on navigational requests.
 *
 * <p>Secure flag: true in production (HTTPS only — prevents cookie interception) false in
 * development (HTTP localhost) Controlled via app.cookie.secure property.
 */
@Service
@RequiredArgsConstructor
public class CookieService {

  private final JwtProperties jwtProperties;

  @org.springframework.beans.factory.annotation.Value("${app.cookie.secure:false}")
  private boolean secureCookies;

  /*
   * application.yml:
   *   app.cookie.secure: false   ← development (HTTP)
   *
   * Production environment variable:
   *   APP_COOKIE_SECURE=true     ← production (HTTPS)
   */

  private static final String ACCESS_TOKEN_COOKIE = "accessToken";
  private static final String REFRESH_TOKEN_COOKIE = "refreshToken";
  private static final String REFRESH_PATH = "/api/v1/auth/refresh";

  // ─────────────────────────────────────────────────────────────
  // SET COOKIES
  // ─────────────────────────────────────────────────────────────

  /**
   * Sets both access and refresh token cookies on the response. Called after successful login,
   * registration (when we issue tokens), and token refresh.
   */
  public void setTokenCookies(
      HttpServletResponse response, String accessToken, String refreshToken) {

    response.addHeader("Set-Cookie", buildAccessTokenCookie(accessToken).toString());
    response.addHeader("Set-Cookie", buildRefreshTokenCookie(refreshToken).toString());
    /*
     * WHY addHeader (not setHeader)?
     * setHeader replaces any existing Set-Cookie header.
     * addHeader appends — required when setting multiple cookies
     * since each needs its own Set-Cookie header.
     */
  }

  // ─────────────────────────────────────────────────────────────
  // CLEAR COOKIES
  // ─────────────────────────────────────────────────────────────

  /**
   * Clears both token cookies by setting maxAge=0. Called on logout.
   *
   * <p>Setting maxAge=0 tells the browser to immediately delete the cookie. We must match the exact
   * path of the original cookie — a cookie with path="/api/v1/auth/refresh" is different from one
   * with path="/" even if they have the same name.
   */
  public void clearTokenCookies(HttpServletResponse response) {
    response.addHeader("Set-Cookie", clearCookie(ACCESS_TOKEN_COOKIE, "/").toString());
    response.addHeader("Set-Cookie", clearCookie(REFRESH_TOKEN_COOKIE, REFRESH_PATH).toString());
  }

  // ─────────────────────────────────────────────────────────────
  // EXTRACT FROM REQUEST
  // ─────────────────────────────────────────────────────────────

  /**
   * Extracts the access token from the request's cookies. Returns null if not present —
   * JwtAuthFilter handles the null case.
   */
  public String extractAccessToken(HttpServletRequest request) {
    return extractCookie(request, ACCESS_TOKEN_COOKIE);
  }

  /**
   * Extracts the refresh token from the request's cookies. Only called by the refresh endpoint —
   * path restriction means the browser only sends this cookie to /api/v1/auth/refresh.
   */
  public String extractRefreshToken(HttpServletRequest request) {
    return extractCookie(request, REFRESH_TOKEN_COOKIE);
  }

  // ─────────────────────────────────────────────────────────────
  // PRIVATE BUILDERS
  // ─────────────────────────────────────────────────────────────

  private ResponseCookie buildAccessTokenCookie(String token) {
    return ResponseCookie.from(ACCESS_TOKEN_COOKIE, token)
        .httpOnly(true)
        .secure(secureCookies)
        .path("/")
        .maxAge(Duration.ofMillis(jwtProperties.getAccessTokenTtl()))
        .sameSite("Strict")
        .build();
  }

  private ResponseCookie buildRefreshTokenCookie(String token) {
    return ResponseCookie.from(REFRESH_TOKEN_COOKIE, token)
        .httpOnly(true)
        .secure(secureCookies)
        .path(REFRESH_PATH)
        .maxAge(Duration.ofMillis(jwtProperties.getRefreshTokenTtl()))
        .sameSite("Strict")
        .build();
  }

  private ResponseCookie clearCookie(String name, String path) {
    return ResponseCookie.from(name, "")
        .httpOnly(true)
        .secure(secureCookies)
        .path(path)
        .maxAge(0)
        .sameSite("Strict")
        .build();
  }

  private String extractCookie(HttpServletRequest request, String name) {
    if (request.getCookies() == null) return null;
    return Arrays.stream(request.getCookies())
        .filter(cookie -> name.equals(cookie.getName()))
        .findFirst()
        .map(jakarta.servlet.http.Cookie::getValue)
        .orElse(null);
  }
}
