package com.example.RideConnect.infrastructure.security;

import com.example.RideConnect.api.exception.ErrorResponse;
import com.example.RideConnect.common.ApiRoutes;
import com.example.RideConnect.common.response.ResponseMessages;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

/**
 * SecurityConfig — the complete Spring Security configuration.
 *
 * <p>Key decisions made here:
 *
 * <p>1. STATELESS session — no HttpSession, no cookies. Every request must carry its own
 * credentials. Currently: HTTP Basic (Authorization: Basic base64(email:password)) Later: JWT
 * Bearer token (Authorization: Bearer <token>) The session policy stays STATELESS in both cases.
 *
 * <p>2. CSRF disabled — correct for stateless REST APIs. CSRF attacks exploit session cookies. No
 * session = no CSRF risk. If you ever add cookie-based auth, re-enable CSRF.
 *
 * <p>3. @EnableMethodSecurity — activates @PreAuthorize on controllers. Without this
 * annotation, @PreAuthorize is silently ignored — one of the most dangerous silent failures in
 * Spring Security.
 *
 * <p>4. Custom AuthenticationEntryPoint — returns our ErrorResponse JSON instead of Spring's
 * default HTML 401 page.
 *
 * <p>5. Custom AccessDeniedHandler — returns our ErrorResponse JSON instead of Spring's default
 * HTML 403 page.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // ← CRITICAL: activates @PreAuthorize
@RequiredArgsConstructor
public class SecurityConfig {

  private final UserDetailsServiceImpl userDetailsService;
  private final ObjectMapper objectMapper; // Spring Boot auto-configures this

  // ═══════════════════════════════════════════════════════════════
  // SECURITY FILTER CHAIN — The HTTP security rules
  // ═══════════════════════════════════════════════════════════════

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        // ── Disable CSRF ───────────────────────────────────────
        .csrf(AbstractHttpConfigurer::disable)

        // ── Session Management ─────────────────────────────────
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            /*
             * STATELESS = Spring never creates an HttpSession.
             * Every request is authenticated independently.
             * This is mandatory for REST APIs and JWT.
             */
            )

        // ── URL Authorization Rules ────────────────────────────
        .authorizeHttpRequests(
            auth ->
                auth

                    /*
                     * RULE ORDER IS CRITICAL.
                     * Spring evaluates rules top to bottom and stops
                     * at the first match. More specific rules MUST
                     * come before less specific ones.
                     *
                     * Current state: POST /users is public so you can
                     * create test users without authentication.
                     *
                     * When register() and login() are implemented:
                     *   .requestMatchers(HttpMethod.POST, "/api/v1/auth/register").permitAll()
                     *   .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                     *   — and POST /users becomes authenticated/admin-only
                     */

                    // Public endpoints — no auth required
                    .requestMatchers(HttpMethod.POST, ApiRoutes.USERS_BASE)
                    .permitAll()

                    // Everything else — must be authenticated
                    // Fine-grained role control is handled by @PreAuthorize
                    .anyRequest()
                    .authenticated())

        // ── Authentication Mechanism ───────────────────────────
        .httpBasic(
            basic -> basic.authenticationEntryPoint(authenticationEntryPoint())
            /*
             * HTTP Basic Auth — TEMPORARY for testing.
             *
             * How it works:
             *   Client sends: Authorization: Basic base64(email:password)
             *   Spring decodes, calls UserDetailsService.loadUserByUsername()
             *   Compares BCrypt hash → grants or denies access
             *
             * When JWT is implemented, this line becomes:
             *   .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
             * And httpBasic() is removed entirely.
             */
            )

        // ── Exception Handling ─────────────────────────────────
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(authenticationEntryPoint())
                    .accessDeniedHandler(accessDeniedHandler()));

    return http.build();
  }

  // ═══════════════════════════════════════════════════════════════
  // AUTHENTICATION PROVIDER
  // ═══════════════════════════════════════════════════════════════

  /**
   * DaoAuthenticationProvider wires together: - HOW to load a user (UserDetailsService) - HOW to
   * verify the password (PasswordEncoder)
   *
   * <p>Spring Security calls this during authentication to: 1. Load the user via
   * UserDetailsService.loadUserByUsername() 2. Verify the submitted password against the stored
   * BCrypt hash 3. Check account state flags (isEnabled, isAccountNonLocked, etc.)
   */
  @Bean
  public AuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
    provider.setPasswordEncoder(passwordEncoder());
    return provider;
  }

  /**
   * AuthenticationManager — used later by the login endpoint.
   *
   * <p>When we build register() and login() in the auth phase, the login service will call:
   * authenticationManager.authenticate( new UsernamePasswordAuthenticationToken(email, password) )
   * This triggers the full authentication flow and returns the authenticated principal — from which
   * we generate a JWT.
   *
   * <p>We expose it as a bean now so it's ready when needed.
   */
  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
      throws Exception {
    return config.getAuthenticationManager();
  }

  // ═══════════════════════════════════════════════════════════════
  // PASSWORD ENCODER
  // ═══════════════════════════════════════════════════════════════

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
    /*
     * Strength 10 (default) = ~100ms per hash on modern hardware.
     * Use BCryptPasswordEncoder(12) for higher security requirements.
     * This is the same bean injected into UserMapper for hashing
     * passwords during user creation.
     */
  }

  // ═══════════════════════════════════════════════════════════════
  // CUSTOM ERROR RESPONSES FOR SECURITY FAILURES
  // ═══════════════════════════════════════════════════════════════

  /**
   * AuthenticationEntryPoint — handles UNAUTHENTICATED requests.
   *
   * <p>Fired when: a request reaches a protected endpoint with no credentials or invalid
   * credentials.
   *
   * <p>WHY a lambda instead of a separate class? The logic is two lines — a full class would be
   * over-engineering. When JWT is added, this becomes slightly more complex (distinguish "no token"
   * from "expired token") and may warrant its own class at that point.
   */
  @Bean
  public AuthenticationEntryPoint authenticationEntryPoint() {
    return (request, response, authException) -> {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType("application/json");

      ErrorResponse errorResponse =
          ErrorResponse.of(
              HttpStatus.UNAUTHORIZED,
              "UNAUTHORIZED",
              ResponseMessages.AUTHENTICATION.REQUIRED(),
              request.getRequestURI());

      response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    };
  }

  /**
   * AccessDeniedHandler — handles UNAUTHORIZED requests.
   *
   * <p>Fired when: an authenticated user tries to access a resource their roles don't permit.
   */
  @Bean
  public AccessDeniedHandler accessDeniedHandler() {
    return (request, response, accessDeniedException) -> {
      response.setStatus(HttpServletResponse.SC_FORBIDDEN);
      response.setContentType("application/json");

      ErrorResponse errorResponse =
          ErrorResponse.of(
              HttpStatus.FORBIDDEN,
              "FORBIDDEN",
              ResponseMessages.AUTHORIZATION.FORBIDDEN(),
              request.getRequestURI());

      response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    };
  }
}
