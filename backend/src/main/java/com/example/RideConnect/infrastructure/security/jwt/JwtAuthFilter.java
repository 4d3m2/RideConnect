package com.example.RideConnect.infrastructure.security.jwt;

import com.example.RideConnect.api.exception.ErrorResponse;
import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import com.example.RideConnect.infrastructure.security.CookieService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * JwtAuthFilter — per-request JWT authentication gate.
 *
 * <p>Runs ONCE per request (OncePerRequestFilter guarantee). Executes BEFORE Spring Security's
 * authorization checks.
 *
 * <p>Three outcomes:
 *
 * <p>1. No Authorization header: → SecurityContext remains empty → Spring Security evaluates the
 * request as anonymous → Public endpoints pass through → Protected endpoints receive 401 from
 * Spring Security
 *
 * <p>2. Invalid/expired token: → Filter writes 401 ErrorResponse directly to response → Filter
 * chain STOPS — request never reaches the controller → GlobalExceptionHandler is NOT involved
 * (filter runs before MVC)
 *
 * <p>3. Valid token: → SecurityContext populated with AuthenticatedUser → Filter chain continues →
 * Controller receives authenticated request → @PreAuthorize evaluates against the populated
 * SecurityContext
 *
 * <p>WHY write the error response here instead of throwing an exception?
 *
 * <p>Filters run OUTSIDE Spring MVC's exception handling pipeline. If a filter throws an exception,
 * GlobalExceptionHandler does NOT catch it. Spring's default error handling kicks in instead —
 * returning an HTML page or Spring's default error JSON, not our ErrorResponse format.
 *
 * <p>To return our consistent ErrorResponse from a filter, we must write directly to
 * HttpServletResponse. This filter owns that responsibility.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

  private final JwtService jwtService;
  private final ObjectMapper objectMapper;
  private final CookieService cookieService;
  /*
   * ObjectMapper for serializing ErrorResponse to JSON.
   * Injected (not new'd) — Spring Boot auto-configures it with
   * the same settings as the rest of the application
   * (null exclusion, date formatting, etc.)
   */

  private static final String BEARER_PREFIX = "Bearer ";

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {

    // ── Step 1: Extract token - cookie first , header fallback ───────────────
    String rawToken = extractToken(request);

    if (rawToken == null) {
      /*
       * No token in cookie OR Authorization header.
       * Pass through — public endpoints work fine,
       * protected endpoints get 401 from Spring Security.
       */
      filterChain.doFilter(request, response);
      return;
    }

    // ── Step 2: Extract the raw token ─────────────────────────
    if (rawToken.isBlank()) {
      log.warn(LogMessages.JWT.FILTER_EMPTY_TOKEN(request.getRequestURI()));
      writeUnauthorizedResponse(response, request, ErrorMessages.AUTH.AUTHORIZATION_TOKEN_EMPTY());
      return;
      /*
       * "Bearer " with nothing after it — malformed header.
       * Reject immediately, don't pass to Spring Security.
       */
    }

    // ── Step 3: Verify token ───────────────────────────────────
    TokenClaims claims;
    try {
      claims = jwtService.verifyAccessToken(rawToken);

    } catch (ExpiredJwtException ex) {
      /*
       * Token is structurally valid and was signed by us,
       * but the exp claim has passed.
       *
       * This is an EXPECTED scenario — tokens expire.
       * The client should call POST /auth/refresh.
       *
       * Log at DEBUG (not WARN) — this is normal operation,
       * not a security concern. Logging at WARN would create
       * noise proportional to our token TTL.
       */
      log.debug(LogMessages.JWT.VERIFY_EXPIRED(extractTokenIdSafely(ex)));
      writeUnauthorizedResponse(response, request, ErrorMessages.AUTH.ACCESS_TOKEN_EXPIRED());
      return;

    } catch (JwtException ex) {
      /*
       * Covers: SignatureException, MalformedJwtException,
       * UnsupportedJwtException, IllegalArgumentException.
       *
       * These are genuinely suspicious — someone sent a token
       * that doesn't match our signature. Could be:
       *   - Old token from before a secret rotation
       *   - Tampered token
       *   - Token from a different service
       *
       * Log at WARN — worth noticing in production.
       */
      log.warn(
          LogMessages.JWT.VERIFY_INVALID_SIGNATURE() + " path={} error={}",
          request.getRequestURI(),
          ex.getMessage());
      writeUnauthorizedResponse(response, request, ErrorMessages.AUTH.INVALID_ACCESS_TOKEN());
      return;
    }

    // ── Step 4: Check if SecurityContext is already populated ──
    if (SecurityContextHolder.getContext().getAuthentication() != null) {
      /*
       * SecurityContext already has an Authentication object.
       * This can happen in certain Spring Security flows where
       * multiple authentication mechanisms are configured.
       *
       * Don't overwrite an existing authentication — pass through.
       * This prevents accidentally downgrading a more-trusted
       * authentication to our JWT-based one.
       */
      filterChain.doFilter(request, response);
      return;
    }

    // ── Step 5: Build AuthenticatedUser from claims ────────────
    AuthenticatedUser principal = AuthenticatedUser.from(claims);
    /*
     * This is the zero-DB-call principal.
     * All data comes from the verified JWT claims:
     *   userId, email, roles, tokenId
     *
     * No UserDetailsService call. No DB round trip.
     * The JWT IS the source of truth for this request.
     */

    // ── Step 6: Build Spring Security's Authentication token ───
    UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(
            principal, // ← principal: accessible via @AuthenticationPrincipal
            null, // ← credentials: null — JWT already verified
            principal.getAuthorities()
            /*
             * Authorities are passed here explicitly.
             * This is what @PreAuthorize("hasAuthority('ROLE_ADMIN')") checks.
             *
             * The three-arg constructor marks the Authentication as
             * "authenticated = true". The two-arg constructor leaves
             * it as unauthenticated. Always use three args here.
             */
            );

    authentication.setDetails(
        new WebAuthenticationDetailsSource().buildDetails(request)
        /*
         * Attaches request details (IP address, session ID) to
         * the Authentication object.
         * Useful for: audit logs, rate limiting, suspicious activity detection.
         * Not required — but costs nothing and adds useful context.
         */
        );

    // ── Step 7: Set SecurityContext ────────────────────────────
    SecurityContextHolder.getContext().setAuthentication(authentication);
    /*
     * From this point forward, for the duration of this request:
     *   SecurityContextHolder.getContext().getAuthentication()
     *   returns our UsernamePasswordAuthenticationToken
     *   with the AuthenticatedUser principal.
     *
     * Spring Security's authorization checks, @PreAuthorize,
     * and @AuthenticationPrincipal all read from here.
     */

    log.debug(LogMessages.JWT.VERIFY_SUCCESS(claims.userId().toString()));

    // ── Step 8: Continue the filter chain ─────────────────────
    filterChain.doFilter(request, response);
    /*
     * Request continues to:
     *   → More filters (if any)
     *   → DispatcherServlet
     *   → Spring Security authorization
     *   → Controller method
     *   → @PreAuthorize evaluated
     */
  }

  // ═══════════════════════════════════════════════════════════════
  // HELPER METHODS
  // ═══════════════════════════════════════════════════════════════

  /**
   * Writes a 401 ErrorResponse directly to the HTTP response.
   *
   * <p>Called when token verification fails. Cannot use GlobalExceptionHandler — filters run
   * outside MVC.
   *
   * <p>Sets: - HTTP status: 401 - Content-Type: application/json - Body: our standard ErrorResponse
   * JSON
   */
  private void writeUnauthorizedResponse(
      HttpServletResponse response, HttpServletRequest request, String message) throws IOException {

    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);

    ErrorResponse errorResponse =
        ErrorResponse.of(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message, request.getRequestURI());

    response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    /*
     * After writing the response, we return — the filter chain is NOT
     * continued. The request ends here with the 401 response.
     *
     * Contrast with the "no header" case above where we call
     * filterChain.doFilter() — the chain continues there.
     */
  }

  /**
   * Safely extracts tokenId from an ExpiredJwtException for logging.
   *
   * <p>ExpiredJwtException carries the Claims even when expired — useful for logging which token
   * expired without re-parsing.
   *
   * <p>Returns "unknown" if extraction fails — never throws from logging.
   */
  private String extractTokenIdSafely(ExpiredJwtException ex) {
    try {
      Object tokenId = ex.getClaims().get("tokenId");
      return tokenId != null ? tokenId.toString() : "unknown";
    } catch (Exception e) {
      return "unknown";
    }
  }

  /**
   * Determines whether this filter should run for a given request.
   *
   * <p>Skips the filter for auth endpoints — they don't need JWT verification because they ARE the
   * mechanism by which tokens are obtained.
   *
   * <p>WHY not just pass through (which we do anyway for missing headers)? Small performance
   * optimization — avoids even checking the header for known-public endpoints. More importantly:
   * documents intent. Reading shouldNotFilter() immediately tells you which paths are exempt from
   * JWT processing.
   */
  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getServletPath();
    return path.equals("/api/v1/auth/login")
        || path.equals("/api/v1/auth/register")
        || path.equals("/api/v1/auth/refresh")
        || path.equals("/api/v1/auth/verify-email")
        || path.startsWith("/oauth2/")
        || path.startsWith("/login/oauth2/"); /*
     * /api/v1/auth/**  → register, login, refresh, verify-email
     *                    These don't need a JWT — they PRODUCE JWTs
     *
     * /oauth2/**       → OAuth2 authorization redirect initiation
     * /login/oauth2/** → OAuth2 callback (Spring handles these)
     *
     * Everything else goes through JWT verification.
     */
  }

  /**
   * Extracts the JWT access token from the request.
   *
   * <p>Priority: 1. Cookie "accessToken" ← browser clients (httpOnly, XSS-safe) 2. Authorization
   * header ← API tools (Postman, curl, mobile clients)
   *
   * <p>WHY support both? Browser clients use cookies — zero JS exposure. API tools and future
   * mobile clients use Authorization headers. Supporting both makes development and testing
   * practical without compromising browser security.
   *
   * <p>Security note: cookie takes priority. If a browser client somehow has both, the cookie wins
   * — it's the secure path.
   */
  private String extractToken(HttpServletRequest request) {
    // Check cookie first
    String cookieToken = cookieService.extractAccessToken(request);
    if (cookieToken != null) {
      return cookieToken;
    }

    // Fall back to Authorization header
    String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
      return authHeader.substring(BEARER_PREFIX.length());
    }

    return null;
  }
}
